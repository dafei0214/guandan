package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 赛事编排与现场计分（支持 5 种赛制 + 手动调桌 + HMAC 防串桌签名）。
 * <ul>
 *   <li>计分：6 分制，每副双上 6:0、头游+三游 5:1、头游+末游 4:2；场分 胜 2 / 平 1 / 负 0，轮空记场分 1。</li>
 *   <li>赛制：1=积分编排赛(瑞士制)、2=随机团团转、3=单循环(贝格尔表)、4=双循环(贝格尔表)、5=单败淘汰赛(蛇形种子+轮空)。</li>
 *   <li>桌码防串桌：HMAC-SHA256 签名绑定 eventId:roundNo:tableId。</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class EventArrangeService {
    public static final int T_WAIT = 0, T_SUBMITTED = 1, T_CONFIRMED = 2, T_DISPUTE = 3, T_BYE = 4;
    public static final int WIN = 2, DRAW = 1, BYE = 1;
    public static final int FMT_SWISS = 1, FMT_RANDOM = 2, FMT_ROUND_ROBIN = 3, FMT_DOUBLE_RR = 4, FMT_ELIM = 5;
    private final GdEventMapper eventMapper;
    private final GdEventSignupMapper signupMapper;
    private final GdEventTableMapper tableMapper;
    private final GdEventScoreMapper scoreMapper;
    private final GdMemberMapper memberMapper;
    private final MemberBizService memberBizService;
    private final NotifyService notifyService;
    private final com.guandan.system.service.ConfigService configService;
    private final ObjectMapper objectMapper;

    /** 生成桌牌二维码 HMAC-SHA256 防串桌签名 */
    public String signTable(Long eventId, Integer roundNo, Long tableId) {
        String secret = configService.get("gd.table.hmacSecret", "GuandanTableHmac2026V25Secret");
        String msg = eventId + ":" + roundNo + ":" + tableId;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(msg.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 8; i++) sb.append(String.format("%02x", raw[i]));
            return sb.toString();
        } catch (Exception ex) {
            return Integer.toHexString(msg.hashCode());
        }
    }

    /** 校验桌牌签名（开启 gd.table.sigStrict=true 时拒绝空签名；使用常量时间比对防时序侧信道） */
    public void verifyTableSig(GdEventTable t, String sig) {
        if (sig == null || sig.isBlank()) {
            if (configService.getBool("gd.table.sigStrict", false)) {
                throw new BizException(403, "缺少桌牌二维码签名，请扫描本轮桌牌码");
            }
            return;
        }
        String expected = signTable(t.getEventId(), t.getRoundNo(), t.getId());
        byte[] a = expected.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        byte[] b = sig.trim().toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        if (!java.security.MessageDigest.isEqual(a, b)) {
            throw new BizException(403, "桌牌二维码签名无效或已跨轮次，请重新扫描本轮桌牌码");
        }
    }

    public GdEvent event(Long id) {
        GdEvent e = eventMapper.selectById(id);
        if (e == null) throw new BizException("赛事不存在");
        return e;
    }

    public boolean individual(GdEvent e) { return e.getPlayMode() == null ? Integer.valueOf(1).equals(e.getEventType()) : e.getPlayMode() == 1; }

    public List<GdEventSignup> entries(Long eventId) {
        return signupMapper.selectList(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, eventId).eq(GdEventSignup::getStatus, 0).orderByAsc(GdEventSignup::getId));
    }

    /** 报名对应的参赛会员：报名人 + 已确认的搭档 */
    public static List<Long> members(GdEventSignup s) {
        List<Long> r = new ArrayList<>();
        if (s == null) return r;
        r.add(s.getMemberId());
        if (s.getPartnerId() != null && Integer.valueOf(2).equals(s.getPartnerStatus())) r.add(s.getPartnerId());
        return r;
    }

    /** 报名ID -> 显示名（个人赛为昵称，队伍赛为队名，未填队名时为“昵称队”） */
    public Map<Long, String> names(GdEvent e, List<GdEventSignup> list) {
        Set<Long> mids = list.stream().flatMap(x -> members(x).stream()).collect(Collectors.toSet());
        Map<Long, String> mn = new HashMap<>();
        if (!mids.isEmpty()) memberMapper.selectBatchIds(mids).forEach(m -> mn.put(m.getId(), m.getNickname()));
        boolean ind = individual(e);
        Map<Long, String> r = new LinkedHashMap<>();
        for (GdEventSignup s : list) {
            String nick = mn.getOrDefault(s.getMemberId(), "选手" + s.getMemberId());
            List<Long> ms = members(s);
            String team = ms.size() > 1 ? nick + "&" + mn.getOrDefault(ms.get(1), "搭档") : nick + "队";
            r.put(s.getId(), ind || s.getTeamName() == null || s.getTeamName().isBlank() ? (ind ? nick : team) : s.getTeamName());
        }
        return r;
    }

    public static List<Long> ids(String side) {
        if (side == null || side.isBlank()) return new ArrayList<>();
        return Arrays.stream(side.split(",")).filter(x -> !x.isBlank()).map(Long::valueOf).collect(Collectors.toCollection(ArrayList::new));
    }

    private static String join(List<Long> l) { return l.stream().map(String::valueOf).collect(Collectors.joining(",")); }

    public List<GdEventTable> tables(Long eventId, Integer round) {
        return tableMapper.selectList(new LambdaQueryWrapper<GdEventTable>().eq(GdEventTable::getEventId, eventId)
                .eq(round != null, GdEventTable::getRoundNo, round).orderByAsc(GdEventTable::getRoundNo).orderByAsc(GdEventTable::getTableNo));
    }

    /** 填充对阵双方名称与“我方” */
    public void fill(GdEvent e, List<GdEventTable> list, Long memberId) {
        List<GdEventSignup> all = signupMapper.selectList(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, e.getId()));
        Map<Long, String> nm = names(e, all);
        Map<Long, List<Long>> owner = all.stream().collect(Collectors.toMap(GdEventSignup::getId, EventArrangeService::members, (a, b) -> a));
        Set<Long> mids = new HashSet<>();
        list.forEach(t -> { if (t.getSubmitMemberId() != null) mids.add(t.getSubmitMemberId()); if (t.getConfirmMemberId() != null) mids.add(t.getConfirmMemberId()); });
        Map<Long, String> mn = new HashMap<>();
        if (!mids.isEmpty()) memberMapper.selectBatchIds(mids).forEach(m -> mn.put(m.getId(), m.getNickname()));
        for (GdEventTable t : list) {
            t.setNamesA(ids(t.getSideA()).stream().map(i -> nm.getOrDefault(i, "-")).collect(Collectors.joining("、")));
            t.setNamesB(t.getSideB() == null ? "轮空" : ids(t.getSideB()).stream().map(i -> nm.getOrDefault(i, "-")).collect(Collectors.joining("、")));
            t.setSubmitName(mn.get(t.getSubmitMemberId()));
            t.setConfirmName(mn.get(t.getConfirmMemberId()));
            if (memberId != null) {
                if (ids(t.getSideA()).stream().anyMatch(i -> owner.getOrDefault(i, List.of()).contains(memberId))) t.setMySide("A");
                else if (ids(t.getSideB()).stream().anyMatch(i -> owner.getOrDefault(i, List.of()).contains(memberId))) t.setMySide("B");
            }
        }
    }

    /** 实时榜单：场分 → 小分 → 净胜小分 → 胜轮数 */
    public List<Map<String, Object>> standings(GdEvent e) {
        List<GdEventSignup> list = entries(e.getId());
        Map<Long, String> nm = names(e, list);
        Map<Long, long[]> acc = new LinkedHashMap<>(); // point, score, against, wins, played
        Map<Long, List<Long>> owner = new HashMap<>();
        for (GdEventSignup s : list) { acc.put(s.getId(), new long[5]); owner.put(s.getId(), members(s)); }
        for (GdEventTable t : tables(e.getId(), null)) {
            if (t.getStatus() == T_BYE) { for (Long i : ids(t.getSideA())) add(acc, i, nz(t.getPointA()), 0, 0, false); continue; }
            if (t.getStatus() != T_CONFIRMED) continue;
            int a = nz(t.getScoreA()), b = nz(t.getScoreB());
            for (Long i : ids(t.getSideA())) add(acc, i, nz(t.getPointA()), a, b, a > b);
            for (Long i : ids(t.getSideB())) add(acc, i, nz(t.getPointB()), b, a, b > a);
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        acc.forEach((id, v) -> {
            Map<String, Object> r = new LinkedHashMap<>();
            List<Long> ms = owner.get(id);
            r.put("signupId", id); r.put("memberId", ms.get(0)); r.put("memberIds", ms); r.put("name", nm.get(id));
            r.put("point", v[0]); r.put("score", v[1]); r.put("against", v[2]); r.put("net", v[1] - v[2]); r.put("wins", v[3]); r.put("played", v[4]);
            rows.add(r);
        });
        rows.sort(Comparator.<Map<String, Object>>comparingLong(r -> -(long) r.get("point")).thenComparingLong(r -> -(long) r.get("score"))
                .thenComparingLong(r -> -(long) r.get("net")).thenComparingLong(r -> -(long) r.get("wins")));
        for (int i = 0; i < rows.size(); i++) rows.get(i).put("rank", i + 1);
        return rows;
    }

    private static void add(Map<Long, long[]> acc, Long id, int point, int score, int against, boolean win) {
        long[] v = acc.get(id);
        if (v == null) return;
        v[0] += point; v[1] += score; v[2] += against; if (win) v[3]++; v[4]++;
    }

    private static int nz(Integer v) { return v == null ? 0 : v; }

    /** 编排下一轮 */
    @Transactional(rollbackFor = Exception.class)
    public int arrangeNext(Long eventId) {
        GdEvent e = event(eventId);
        if (e.getStatus() != null && e.getStatus() >= 2) throw new BizException("赛事已结束或已取消");
        int cur = nz(e.getCurrentRound());
        if (cur > 0) {
            long pending = tableMapper.selectCount(new LambdaQueryWrapper<GdEventTable>().eq(GdEventTable::getEventId, eventId)
                    .eq(GdEventTable::getRoundNo, cur).notIn(GdEventTable::getStatus, T_CONFIRMED, T_BYE));
            if (pending > 0) throw new BizException("第 " + cur + " 轮还有 " + pending + " 桌成绩未确认，确认后再编排下一轮");
        }
        if (e.getTotalRounds() != null && e.getTotalRounds() > 0 && cur >= e.getTotalRounds()) throw new BizException("已完成全部 " + e.getTotalRounds() + " 轮，请结束赛事并发放积分");
        boolean ind = individual(e);
        List<GdEventSignup> list = entries(eventId);
        int per = ind ? 4 : 2;
        if (list.size() < per) throw new BizException("有效报名不足 " + per + (ind ? " 人" : " 队") + "，无法编排");
        int fmt = e.getFormat() == null ? FMT_SWISS : e.getFormat();
        int round = cur + 1, no = 0;
        List<GdEventTable> created = new ArrayList<>();

        // 赛制 3/4：贝格尔表单循环 / 双循环（适用于队伍赛）
        if (!ind && (fmt == FMT_ROUND_ROBIN || fmt == FMT_DOUBLE_RR)) {
            List<Long> arr = new ArrayList<>(list.stream().map(GdEventSignup::getId).toList());
            Long BYE_ID = -1L;
            if (arr.size() % 2 == 1) arr.add(BYE_ID);
            int n = arr.size();
            int singleRounds = n - 1;
            int totalAllowed = fmt == FMT_DOUBLE_RR ? singleRounds * 2 : singleRounds;
            if (round > totalAllowed) throw new BizException("已完成全部 " + totalAllowed + " 轮" + (fmt == FMT_DOUBLE_RR ? "双循环" : "单循环") + "对阵，请结束赛事");
            boolean reverseSide = round > singleRounds;
            int rrIdx = (round - 1) % singleRounds;
            // 贝格尔表顺时针轮转 rrIdx 次（固定 arr[0]）
            for (int k = 0; k < rrIdx; k++) {
                Long last = arr.remove(n - 1);
                arr.add(1, last);
            }
            for (int i = 0; i < n / 2; i++) {
                Long a = reverseSide ? arr.get(n - 1 - i) : arr.get(i);
                Long b = reverseSide ? arr.get(i) : arr.get(n - 1 - i);
                if (BYE_ID.equals(a) || BYE_ID.equals(b)) {
                    Long real = BYE_ID.equals(a) ? b : a;
                    GdEventTable bye = newTable(eventId, round, ++no, List.of(real), null);
                    bye.setStatus(T_BYE); bye.setPointA(BYE); bye.setScoreA(0); bye.setRemark("贝格尔表轮空，记场分 " + BYE);
                    created.add(bye);
                } else {
                    created.add(newTable(eventId, round, ++no, List.of(a), List.of(b)));
                }
            }
        } else if (!ind && fmt == FMT_ELIM) {
            // 赛制 5：单败淘汰赛（首轮按段位/积分种子蛇形排位+轮空；次轮起取上轮胜者晋级）
            List<Long> alive = new ArrayList<>();
            if (cur == 0) {
                Map<Long, Integer> seedScore = new HashMap<>();
                Set<Long> mids = list.stream().map(GdEventSignup::getMemberId).collect(Collectors.toSet());
                Map<Long, GdMember> mm = mids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
                for (GdEventSignup s : list) {
                    GdMember gm = mm.get(s.getMemberId());
                    seedScore.put(s.getId(), gm == null ? 0 : nz(gm.getRankLevel()) * 10000 + nz(gm.getPoints()));
                }
                alive.addAll(list.stream().map(GdEventSignup::getId)
                        .sorted(Comparator.comparingInt(id -> -seedScore.getOrDefault(id, 0))).toList());
            } else {
                for (GdEventTable prev : tables(eventId, cur)) {
                    if (prev.getStatus() == T_BYE) {
                        alive.addAll(ids(prev.getSideA()));
                    } else {
                        int sa = nz(prev.getScoreA()), sb = nz(prev.getScoreB());
                        alive.addAll(ids(sa >= sb ? prev.getSideA() : prev.getSideB()));
                    }
                }
                if (alive.size() < 2) throw new BizException("单败淘汰赛已决出冠军，请点击“结束并发放积分”");
            }
            int pow2 = 1;
            while (pow2 < alive.size()) pow2 <<= 1;
            int byes = pow2 - alive.size();
            // 种子高位优先享受首轮轮空
            for (int i = 0; i < byes && i < alive.size(); i++) {
                GdEventTable bye = newTable(eventId, round, ++no, List.of(alive.get(i)), null);
                bye.setStatus(T_BYE); bye.setPointA(WIN); bye.setScoreA(0); bye.setRemark("种子轮空直接晋级");
                created.add(bye);
            }
            List<Long> play = new ArrayList<>(alive.subList(Math.min(byes, alive.size()), alive.size()));
            // 蛇形配对：强对弱避免强强过早相遇
            int l = 0, r = play.size() - 1;
            while (l < r) {
                created.add(newTable(eventId, round, ++no, List.of(play.get(l++)), List.of(play.get(r--))));
            }
        } else {
            // 赛制 1（积分编排/瑞士制）& 赛制 2（随机团团转）& 个人赛
            List<Long> order = new ArrayList<>(list.stream().map(GdEventSignup::getId).toList());
            Collections.shuffle(order);
            boolean byScore = cur > 0 && fmt != FMT_RANDOM;
            if (byScore) {
                Map<Long, Integer> pos = new HashMap<>();
                List<Map<String, Object>> st = standings(e);
                for (int i = 0; i < st.size(); i++) pos.put((Long) st.get(i).get("signupId"), i);
                order.sort(Comparator.comparingInt(id -> pos.getOrDefault(id, Integer.MAX_VALUE)));
            }
            Map<Long, Set<Long>> met = new HashMap<>();
            for (GdEventTable t : tables(eventId, null)) {
                if (t.getSideB() == null) continue;
                for (Long a : ids(t.getSideA())) for (Long b : ids(t.getSideB())) {
                    met.computeIfAbsent(a, k -> new HashSet<>()).add(b);
                    met.computeIfAbsent(b, k -> new HashSet<>()).add(a);
                }
            }
            if (ind) {
                while (order.size() >= 4) {
                    List<Long> g = new ArrayList<>(order.subList(0, 4));
                    order.subList(0, 4).clear();
                    created.add(newTable(eventId, round, ++no, List.of(g.get(0), g.get(3)), List.of(g.get(1), g.get(2))));
                }
            } else {
                while (order.size() >= 2) {
                    Long a = order.remove(0);
                    int pick = 0;
                    if (byScore) for (int i = 0; i < order.size(); i++) if (!met.getOrDefault(a, Set.of()).contains(order.get(i))) { pick = i; break; }
                    Long b = order.remove(pick);
                    created.add(newTable(eventId, round, ++no, List.of(a), List.of(b)));
                }
            }
            if (!order.isEmpty()) {
                GdEventTable bye = newTable(eventId, round, ++no, order, null);
                bye.setStatus(T_BYE); bye.setPointA(BYE); bye.setScoreA(0); bye.setRemark("轮空，记场分 " + BYE);
                created.add(bye);
            }
        }
        created.forEach(tableMapper::insert);
        GdEvent u = new GdEvent();
        u.setId(eventId); u.setCurrentRound(round);
        if (e.getStatus() == null || e.getStatus() == 0) u.setStatus(1);
        eventMapper.updateById(u);
        Map<Long, List<Long>> owner = list.stream().collect(Collectors.toMap(GdEventSignup::getId, EventArrangeService::members, (x, y) -> x));
        for (GdEventTable t : created) {
            List<Long> all = new ArrayList<>(ids(t.getSideA())); all.addAll(ids(t.getSideB()));
            for (Long sid : all) for (Long mid : owner.getOrDefault(sid, List.of())) notifyService.send(mid, NotifyService.TYPE_EVENT, "第 " + round + " 轮对阵已出",
                    "【" + e.getName() + "】第 " + round + " 轮" + (t.getStatus() == T_BYE ? "您本轮轮空（记场分 " + BYE + "）" : "您在 " + t.getTableNo() + " 号桌，请就位；赛后扫描桌牌二维码录分"), eventId, false);
        }
        return round;
    }

    private GdEventTable newTable(Long eventId, int round, int no, List<Long> a, List<Long> b) {
        GdEventTable t = new GdEventTable();
        t.setEventId(eventId); t.setRoundNo(round); t.setTableNo(no);
        t.setSideA(join(a)); t.setSideB(b == null ? null : join(b));
        t.setStatus(T_WAIT);
        return t;
    }

    /** 撤销当前轮编排（尚未录入任何成绩时可用） */
    @Transactional(rollbackFor = Exception.class)
    public int undoRound(Long eventId) {
        GdEvent e = event(eventId);
        int cur = nz(e.getCurrentRound());
        if (cur == 0) throw new BizException("尚未编排");
        long scored = tableMapper.selectCount(new LambdaQueryWrapper<GdEventTable>().eq(GdEventTable::getEventId, eventId).eq(GdEventTable::getRoundNo, cur)
                .in(GdEventTable::getStatus, T_SUBMITTED, T_CONFIRMED, T_DISPUTE));
        if (scored > 0) throw new BizException("第 " + cur + " 轮已有成绩，不能撤销");
        tableMapper.delete(new LambdaQueryWrapper<GdEventTable>().eq(GdEventTable::getEventId, eventId).eq(GdEventTable::getRoundNo, cur));
        eventMapper.update(null, new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, eventId).set(GdEvent::getCurrentRound, cur - 1));
        return cur - 1;
    }

    /** 手动调桌：互换两桌的桌号，或互换两桌的对阵 B 方 */
    @Transactional(rollbackFor = Exception.class)
    public void swapTables(Long tableIdA, Long tableIdB, String mode, String operator) {
        if (tableIdA == null || tableIdB == null || tableIdA.equals(tableIdB)) throw new BizException("请选择两张不同的对阵桌");
        GdEventTable a = table(tableIdA), b = table(tableIdB);
        if (!a.getEventId().equals(b.getEventId()) || !a.getRoundNo().equals(b.getRoundNo()))
            throw new BizException("仅支持在同一赛事的同一轮次内调桌");
        if ("sideB".equalsIgnoreCase(mode)) {
            if (a.getStatus() == T_CONFIRMED || b.getStatus() == T_CONFIRMED || a.getStatus() == T_BYE || b.getStatus() == T_BYE)
                throw new BizException("已确认成绩或轮空桌不可交换对手");
            String tmp = a.getSideB(); a.setSideB(b.getSideB()); b.setSideB(tmp);
            a.setRemark("手动调桌交换对手（" + operator + "）");
            b.setRemark("手动调桌交换对手（" + operator + "）");
        } else {
            Integer tmpNo = a.getTableNo(); a.setTableNo(b.getTableNo()); b.setTableNo(tmpNo);
            a.setRemark("手动调整桌号（" + operator + "）");
            b.setRemark("手动调整桌号（" + operator + "）");
        }
        tableMapper.updateById(a);
        tableMapper.updateById(b);
    }

    // ---------------- 计分 ----------------
    public List<Map<String, Object>> parseDeals(String json) {
        if (json == null || json.isBlank()) return new ArrayList<>();
        try { return objectMapper.readValue(json, new TypeReference<>() {}); } catch (Exception ex) { return new ArrayList<>(); }
    }

    /** 按 6 分制计算双方小分 */
    public int[] compute(List<Map<String, Object>> deals) {
        if (deals == null || deals.isEmpty()) throw new BizException("请至少录入一副结果");
        if (deals.size() > 40) throw new BizException("单桌最多录入 40 副");
        int a = 0, b = 0;
        for (Map<String, Object> d : deals) {
            String w = String.valueOf(d.get("w"));
            int t = d.get("t") == null ? 0 : Integer.parseInt(String.valueOf(d.get("t")));
            if (!("A".equals(w) || "B".equals(w)) || t < 1 || t > 3) throw new BizException("每副结果格式不正确");
            int win = 7 - t, lose = t - 1; // 1→6:0  2→5:1  3→4:2
            if ("A".equals(w)) { a += win; b += lose; } else { b += win; a += lose; }
        }
        return new int[]{a, b};
    }

    private void applyScore(GdEventTable t, int a, int b) {
        t.setScoreA(a); t.setScoreB(b);
        t.setPointA(a > b ? WIN : a == b ? DRAW : 0);
        t.setPointB(b > a ? WIN : a == b ? DRAW : 0);
    }

    private GdEventTable table(Long id) {
        GdEventTable t = tableMapper.selectById(id);
        if (t == null) throw new BizException("对阵桌不存在");
        return t;
    }

    /** 选手扫码录分 */
    @Transactional(rollbackFor = Exception.class)
    public GdEventTable submit(Long tableId, Long memberId, List<Map<String, Object>> deals) {
        GdEventTable t = table(tableId);
        GdEvent e = event(t.getEventId());
        if (!Integer.valueOf(1).equals(e.getStatus())) throw new BizException("赛事未在进行中");
        if (!t.getRoundNo().equals(e.getCurrentRound())) throw new BizException("该桌不是当前轮次，无法录分");
        fill(e, new ArrayList<>(List.of(t)), memberId);
        if (t.getMySide() == null) throw new BizException(403, "您不是本桌选手，不能录分");
        if (t.getStatus() == T_BYE || t.getStatus() == T_CONFIRMED) throw new BizException("本桌成绩已确认");
        if (t.getStatus() == T_SUBMITTED && !t.getMySide().equals(t.getSubmitSide())) throw new BizException("对方已提交成绩，请核对后确认或提出异议");
        int[] s = compute(deals);
        try { t.setDeals(objectMapper.writeValueAsString(deals)); } catch (Exception ex) { throw new BizException("成绩格式不正确"); }
        applyScore(t, s[0], s[1]);
        t.setStatus(T_SUBMITTED); t.setSubmitMemberId(memberId); t.setSubmitSide(t.getMySide()); t.setSubmitTime(LocalDateTime.now());
        t.setConfirmMemberId(null); t.setConfirmTime(null); t.setRemark(null);
        tableMapper.update(t, new LambdaUpdateWrapper<GdEventTable>().eq(GdEventTable::getId, t.getId())
                .set(GdEventTable::getConfirmMemberId, null).set(GdEventTable::getConfirmTime, null).set(GdEventTable::getRemark, null));
        String other = "A".equals(t.getMySide()) ? t.getSideB() : t.getSideA();
        for (Long sid : ids(other)) {
            GdEventSignup su = signupMapper.selectById(sid);
            for (Long mid : members(su)) notifyService.send(mid, NotifyService.TYPE_EVENT, "请确认本桌成绩",
                    "【" + e.getName() + "】第 " + t.getRoundNo() + " 轮 " + t.getTableNo() + " 号桌成绩已提交（" + s[0] + ":" + s[1] + "），请核对确认", e.getId(), false);
        }
        return t;
    }

    /** 对方选手确认 / 提出异议 */
    @Transactional(rollbackFor = Exception.class)
    public GdEventTable confirm(Long tableId, Long memberId, boolean agree, String reason) {
        GdEventTable t = table(tableId);
        GdEvent e = event(t.getEventId());
        fill(e, new ArrayList<>(List.of(t)), memberId);
        if (t.getStatus() != T_SUBMITTED) throw new BizException("当前没有待确认的成绩");
        if (t.getMySide() == null) throw new BizException(403, "您不是本桌选手");
        if (t.getMySide().equals(t.getSubmitSide())) throw new BizException("需由对方选手确认");
        if (agree) {
            t.setStatus(T_CONFIRMED); t.setConfirmMemberId(memberId); t.setConfirmTime(LocalDateTime.now());
        } else {
            t.setStatus(T_DISPUTE); t.setRemark("对方有异议：" + (reason == null || reason.isBlank() ? "未填写原因" : reason) + "，请重新录分或联系裁判");
            if (t.getSubmitMemberId() != null) notifyService.send(t.getSubmitMemberId(), NotifyService.TYPE_EVENT, "成绩有异议",
                    "【" + e.getName() + "】" + t.getTableNo() + " 号桌：" + t.getRemark(), e.getId(), false);
        }
        tableMapper.updateById(t);
        return t;
    }

    /** 裁判在后台录入/改判 */
    @Transactional(rollbackFor = Exception.class)
    public GdEventTable judge(Long tableId, List<Map<String, Object>> deals, Integer scoreA, Integer scoreB, String remark, String operator) {
        GdEventTable t = table(tableId);
        if (t.getStatus() == T_BYE) throw new BizException("轮空桌无需录分");
        if (deals != null && !deals.isEmpty()) {
            int[] s = compute(deals);
            try { t.setDeals(objectMapper.writeValueAsString(deals)); } catch (Exception ex) { throw new BizException("成绩格式不正确"); }
            applyScore(t, s[0], s[1]);
        } else {
            if (scoreA == null || scoreB == null || scoreA < 0 || scoreB < 0) throw new BizException("请录入每副结果或双方小分");
            applyScore(t, scoreA, scoreB);
        }
        t.setStatus(T_CONFIRMED); t.setConfirmTime(LocalDateTime.now());
        t.setRemark("裁判录入（" + operator + "）" + (remark == null || remark.isBlank() ? "" : "：" + remark));
        tableMapper.updateById(t);
        return t;
    }

    /** 结束赛事：按榜单写入成绩与积分（冠军 100%，亚军 70%，季军 50%，其余 20%） */
    @Transactional(rollbackFor = Exception.class)
    public int finish(Long eventId) {
        GdEvent e = event(eventId);
        if (e.getStatus() != null && e.getStatus() >= 2) throw new BizException("赛事已结束");
        int cur = nz(e.getCurrentRound());
        if (cur == 0) throw new BizException("赛事尚未编排对阵");
        long pending = tableMapper.selectCount(new LambdaQueryWrapper<GdEventTable>().eq(GdEventTable::getEventId, eventId).notIn(GdEventTable::getStatus, T_CONFIRMED, T_BYE));
        if (pending > 0) throw new BizException("还有 " + pending + " 桌成绩未确认");
        if (scoreMapper.selectCount(new LambdaQueryWrapper<GdEventScore>().eq(GdEventScore::getEventId, eventId)) > 0) throw new BizException("该赛事已录入过成绩，请在“成绩积分录入”中维护");
        int champ = e.getChampionPoints() == null ? 100 : e.getChampionPoints();
        List<Map<String, Object>> st = standings(e);
        for (Map<String, Object> r : st) {
            int rank = (int) r.get("rank");
            double pct = rank == 1 ? 1 : rank == 2 ? 0.7 : rank == 3 ? 0.5 : 0.2;
            int pts = Math.max(1, (int) Math.round(champ * pct));
            @SuppressWarnings("unchecked") List<Long> ms = (List<Long>) r.get("memberIds");
            for (Long mid : ms) {
            GdEventScore s = new GdEventScore();
            s.setEventId(eventId); s.setMemberId(mid); s.setRanking(rank); s.setPoints(pts);
            s.setRemark("场分 " + r.get("point") + "，小分 " + r.get("score") + "（现场计分自动生成）");
            scoreMapper.insert(s);
            memberBizService.addPoints(mid, pts, MemberBizService.POINT_EVENT, eventId, "【" + e.getName() + "】第 " + rank + " 名");
            GdMember m = memberMapper.selectById(mid);
            if (m != null) { GdMember u = new GdMember(); u.setId(mid); u.setMatchCount(nz(m.getMatchCount()) + 1); memberMapper.updateById(u); }
            notifyService.send(mid, NotifyService.TYPE_EVENT, "赛事成绩已公布", "【" + e.getName() + "】您获得第 " + rank + " 名，积分 +" + pts, eventId, false);
            }
        }
        GdEvent u = new GdEvent(); u.setId(eventId); u.setStatus(2);
        eventMapper.updateById(u);
        return st.size();
    }
}
