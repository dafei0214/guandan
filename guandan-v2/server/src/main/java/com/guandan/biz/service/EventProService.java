package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * v2.9 专业办赛引擎（对标并超越云智掼牌 + 掼友赛事移动端办赛）：
 * 1. 一键复制赛事
 * 2. 6 因子破同分总榜（总积分/级差分/升级数/对手分/累计分/胜轮次）与团体前 N 对成绩
 * 3. 同单位对战检测、桌次锁定/解锁、临时加删桌、单人自动配对组队
 * 4. 2~A+ 级数与 8 种判罚录分、奖惩微调、单桌锁定/解锁
 * 5. 现场签到检录、重名/段位ID 排重、10s 签到墙投屏数据
 * 6. 工作人员分桌与历史赛事一键拉取
 * 7. 现场抽奖（自动同步已签到选手/工作人员、随机抽签留痕）
 */
@Service
@RequiredArgsConstructor
public class EventProService {
    public static final List<String> LEVELS = List.of("2","3","4","5","6","7","8","9","10","J","Q","K","A","A+");
    public static final Map<Integer, String> PENALTY_NAMES = Map.of(
            0, "正常", 1, "判负", 2, "弃权", 3, "犯规", 4, "轮空", 5, "违例", 6, "取消资格", 7, "警告"
    );
    private static final SecureRandom RND = new SecureRandom();

    private final GdEventMapper eventMapper;
    private final GdEventSignupMapper signupMapper;
    private final GdEventTableMapper tableMapper;
    private final GdMemberMapper memberMapper;
    private final GdEventWorkerMapper workerMapper;
    private final GdEventLotteryItemMapper lotteryItemMapper;
    private final GdEventLotteryLogMapper lotteryLogMapper;
    private final EventArrangeService arrangeService;
    private final ObjectMapper objectMapper;

    /** 一键复制赛事（保留赛制、规则与安全告知书，重置人数与轮次） */
    @Transactional(rollbackFor = Exception.class)
    public GdEvent copyEvent(Long id, String newName) {
        GdEvent src = arrangeService.event(id);
        GdEvent dst = new GdEvent();
        dst.setName(newName != null && !newName.isBlank() ? newName.trim() : src.getName() + "（复制）");
        dst.setCover(src.getCover());
        dst.setEventType(src.getEventType());
        dst.setEventTag(src.getEventTag() == null ? 1 : src.getEventTag());
        dst.setBaseId(src.getBaseId());
        dst.setOrgId(src.getOrgId());
        LocalDateTime start = LocalDateTime.now().plusDays(7).withHour(14).withMinute(0).withSecond(0).withNano(0);
        dst.setStartTime(start);
        dst.setEndTime(start.plusHours(4));
        dst.setSignupEndTime(start.minusHours(2));
        dst.setMaxPlayers(src.getMaxPlayers());
        dst.setSignupCount(0);
        dst.setChampionPoints(src.getChampionPoints());
        dst.setFeeAmount(src.getFeeAmount());
        dst.setPlayMode(src.getPlayMode());
        dst.setFormat(src.getFormat());
        dst.setTotalRounds(src.getTotalRounds());
        dst.setScoringRuleVersion(src.getScoringRuleVersion());
        dst.setCurrentRound(0);
        dst.setDealsPerRound(src.getDealsPerRound() == null ? 9 : src.getDealsPerRound());
        dst.setRoundMinutes(src.getRoundMinutes() == null ? 50 : src.getRoundMinutes());
        dst.setAvoidSameUnit(src.getAvoidSameUnit() == null ? 0 : src.getAvoidSameUnit());
        dst.setByePoints(src.getByePoints() == null ? new BigDecimal("2.0") : src.getByePoints());
        dst.setByeCountWin(src.getByeCountWin() == null ? 0 : src.getByeCountWin());
        dst.setAllowRematch(src.getAllowRematch() == null ? 0 : src.getAllowRematch());
        dst.setRankFactors(src.getRankFactors() == null ? "point,net,score,opponent,cumul,wins" : src.getRankFactors());
        dst.setTeamTopN(src.getTeamTopN() == null ? 2 : src.getTeamTopN());
        dst.setRoundLocked(0);
        dst.setRules(src.getRules());
        dst.setIntro(src.getIntro());
        dst.setSafetyNotice(src.getSafetyNotice());
        dst.setContactName(src.getContactName());
        dst.setContactPhone(src.getContactPhone());
        dst.setScreenConfig(src.getScreenConfig());
        dst.setStatus(0);
        eventMapper.insert(dst);
        return dst;
    }

    /** 6 因子专业实时榜单：支持总积分/级差分/升级数/对手分(Buchholz)/累计分/胜轮次 + 奖惩微调 */
    public List<Map<String, Object>> proStandings(GdEvent e) {
        List<GdEventSignup> entries = arrangeService.entries(e.getId());
        Map<Long, String> nm = arrangeService.names(e, entries);
        Map<Long, GdEventSignup> sMap = entries.stream().collect(Collectors.toMap(GdEventSignup::getId, x -> x, (a, b) -> a));
        List<GdEventTable> allTables = arrangeService.tables(e.getId(), null);

        double byePt = e.getByePoints() == null ? 2.0 : e.getByePoints().doubleValue();
        boolean byeWin = Integer.valueOf(1).equals(e.getByeCountWin());

        Map<Long, double[]> acc = new LinkedHashMap<>(); // [0]=point,[1]=score(升级数/小分),[2]=against,[3]=wins,[4]=played,[5]=adjPt,[6]=adjNet,[7]=cumul
        Map<Long, List<Long>> opponents = new HashMap<>();
        for (GdEventSignup s : entries) {
            acc.put(s.getId(), new double[8]);
            opponents.put(s.getId(), new ArrayList<>());
        }

        // 按轮次累加，支持计算累计分（渐进分 Progressive/Cumulative score）
        int maxRound = allTables.stream().mapToInt(t -> nz(t.getRoundNo())).max().orElse(0);
        for (int r = 1; r <= maxRound; r++) {
            final int round = r;
            for (GdEventTable t : allTables) {
                if (nz(t.getRoundNo()) != round) continue;
                if (t.getStatus() == EventArrangeService.T_BYE) {
                    double pt = t.getPointA() != null && t.getPointA() > 0 ? Math.max(t.getPointA(), byePt == 1.5 ? 1.5 : t.getPointA()) : byePt;
                    for (Long id : EventArrangeService.ids(t.getSideA())) {
                        double[] v = acc.get(id);
                        if (v == null) continue;
                        v[0] += pt;
                        v[1] += nz(t.getScoreA());
                        if (byeWin) v[3] += 1;
                        v[4] += 1;
                    }
                    continue;
                }
                if (t.getStatus() != EventArrangeService.T_CONFIRMED) continue;
                int sa = nz(t.getScoreA()), sb = nz(t.getScoreB());
                double pa = nz(t.getPointA()), pb = nz(t.getPointB());
                double adja = t.getAdjPointA() == null ? 0.0 : t.getAdjPointA().doubleValue();
                double adjb = t.getAdjPointB() == null ? 0.0 : t.getAdjPointB().doubleValue();
                int ana = nz(t.getAdjNetA()), anb = nz(t.getAdjNetB());
                List<Long> aIds = EventArrangeService.ids(t.getSideA());
                List<Long> bIds = EventArrangeService.ids(t.getSideB());
                for (Long id : aIds) {
                    double[] v = acc.get(id);
                    if (v == null) continue;
                    v[0] += pa + adja; v[1] += sa; v[2] += sb;
                    if (sa > sb || Integer.valueOf(1).equals(t.getPenaltyB()) || Integer.valueOf(2).equals(t.getPenaltyB())) v[3] += 1;
                    v[4] += 1; v[5] += adja; v[6] += ana;
                    opponents.get(id).addAll(bIds);
                }
                for (Long id : bIds) {
                    double[] v = acc.get(id);
                    if (v == null) continue;
                    v[0] += pb + adjb; v[1] += sb; v[2] += sa;
                    if (sb > sa || Integer.valueOf(1).equals(t.getPenaltyA()) || Integer.valueOf(2).equals(t.getPenaltyA())) v[3] += 1;
                    v[4] += 1; v[5] += adjb; v[6] += anb;
                    opponents.get(id).addAll(aIds);
                }
            }
            // 每轮结束累加当前总场分到累计分
            for (double[] v : acc.values()) v[7] += v[0];
        }

        List<Map<String, Object>> rows = new ArrayList<>();
        for (GdEventSignup s : entries) {
            Long id = s.getId();
            double[] v = acc.get(id);
            double oppSum = 0.0;
            for (Long oid : opponents.getOrDefault(id, List.of())) {
                double[] ov = acc.get(oid);
                if (ov != null) oppSum += ov[0];
            }
            List<Long> ms = EventArrangeService.members(s);
            long net = Math.round(v[1] - v[2] + v[6]);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("signupId", id);
            row.put("fixedNo", s.getFixedNo() != null ? s.getFixedNo() : ("SC" + String.format("%03d", id)));
            row.put("memberId", ms.get(0));
            row.put("memberIds", ms);
            row.put("name", nm.get(id));
            row.put("unitName", s.getUnitName() == null ? "个人" : s.getUnitName());
            row.put("rankCertNo", s.getRankCertNo() == null ? "" : s.getRankCertNo());
            row.put("point", round1(v[0]));
            row.put("score", Math.round(v[1])); // 升级数/总小分
            row.put("against", Math.round(v[2]));
            row.put("net", net); // 级差分
            row.put("opponent", round1(oppSum)); // 对手分
            row.put("cumul", round1(v[7])); // 累计分
            row.put("wins", Math.round(v[3])); // 胜轮次
            row.put("played", Math.round(v[4]));
            row.put("adjPoint", round1(v[5]));
            row.put("adjNet", Math.round(v[6]));
            row.put("checkedIn", nz(s.getCheckedIn()));
            rows.add(row);
        }

        String factorStr = e.getRankFactors() == null || e.getRankFactors().isBlank()
                ? "point,net,score,opponent,cumul,wins" : e.getRankFactors();
        List<String> factors = Arrays.stream(factorStr.split(",")).map(String::trim).filter(x -> !x.isEmpty()).toList();
        rows.sort((a, b) -> {
            for (String f : factors) {
                double va = numVal(a.get(f)), vb = numVal(b.get(f));
                int cmp = Double.compare(vb, va);
                if (cmp != 0) return cmp;
            }
            return Long.compare((Long) a.get("signupId"), (Long) b.get("signupId"));
        });
        for (int i = 0; i < rows.size(); i++) rows.get(i).put("rank", i + 1);
        return rows;
    }

    /** 团体成绩榜：按单位/地区取前 teamTopN 对选手成绩累加 */
    public List<Map<String, Object>> teamStandings(GdEvent e) {
        int topN = e.getTeamTopN() == null || e.getTeamTopN() < 1 ? 2 : e.getTeamTopN();
        List<Map<String, Object>> ind = proStandings(e);
        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> r : ind) {
            String u = String.valueOf(r.getOrDefault("unitName", "")).trim();
            if (u.isEmpty() || "个人".equals(u)) continue;
            grouped.computeIfAbsent(u, k -> new ArrayList<>()).add(r);
        }
        List<Map<String, Object>> out = new ArrayList<>();
        for (var en : grouped.entrySet()) {
            List<Map<String, Object>> pick = en.getValue().stream().limit(topN).toList();
            double pt = 0, opp = 0, cumul = 0, adjPt = 0;
            long net = 0, score = 0, wins = 0, adjNet = 0;
            List<String> members = new ArrayList<>();
            for (Map<String, Object> p : pick) {
                pt += numVal(p.get("point"));
                net += Math.round(numVal(p.get("net")));
                score += Math.round(numVal(p.get("score")));
                opp += numVal(p.get("opponent"));
                cumul += numVal(p.get("cumul"));
                wins += Math.round(numVal(p.get("wins")));
                adjPt += numVal(p.get("adjPoint"));
                adjNet += Math.round(numVal(p.get("adjNet")));
                members.add(p.get("name") + "(第" + p.get("rank") + "名)");
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("unitName", en.getKey());
            row.put("pairCount", en.getValue().size());
            row.put("counted", pick.size());
            row.put("point", round1(pt));
            row.put("net", net);
            row.put("score", score);
            row.put("opponent", round1(opp));
            row.put("cumul", round1(cumul));
            row.put("wins", wins);
            row.put("adjPoint", round1(adjPt));
            row.put("adjNet", adjNet);
            row.put("detail", String.join("、", members));
            out.add(row);
        }
        out.sort(Comparator.<Map<String, Object>>comparingDouble(r -> -numVal(r.get("point")))
                .thenComparingDouble(r -> -numVal(r.get("net")))
                .thenComparingDouble(r -> -numVal(r.get("score")))
                .thenComparingDouble(r -> -numVal(r.get("opponent"))));
        for (int i = 0; i < out.size(); i++) out.get(i).put("rank", i + 1);
        return out;
    }

    /** 查询指定轮次的同单位相碰桌次 */
    public List<Map<String, Object>> sameUnitConflicts(Long eventId, int roundNo) {
        Map<Long, String> units = signupMapper.selectList(new LambdaQueryWrapper<GdEventSignup>()
                        .eq(GdEventSignup::getEventId, eventId))
                .stream().filter(s -> s.getUnitName() != null && !s.getUnitName().isBlank())
                .collect(Collectors.toMap(GdEventSignup::getId, GdEventSignup::getUnitName, (a, b) -> a));
        GdEvent e = arrangeService.event(eventId);
        List<GdEventTable> tables = arrangeService.tables(eventId, roundNo);
        arrangeService.fill(e, tables, null);
        List<Map<String, Object>> hits = new ArrayList<>();
        for (GdEventTable t : tables) {
            if (t.getStatus() == EventArrangeService.T_BYE) continue;
            Set<String> ua = EventArrangeService.ids(t.getSideA()).stream().map(units::get).filter(Objects::nonNull).collect(Collectors.toSet());
            Set<String> ub = EventArrangeService.ids(t.getSideB()).stream().map(units::get).filter(Objects::nonNull).collect(Collectors.toSet());
            ua.retainAll(ub);
            if (!ua.isEmpty()) {
                hits.add(Map.of(
                        "tableId", t.getId(), "tableNo", t.getTableNo(),
                        "namesA", t.getNamesA(), "namesB", t.getNamesB(),
                        "unit", String.join("、", ua)
                ));
            }
        }
        return hits;
    }

    /** 桌次锁定 / 解除锁定 */
    public int toggleRoundLock(Long eventId, boolean lock) {
        arrangeService.event(eventId);
        int val = lock ? 1 : 0;
        eventMapper.update(null, new LambdaUpdateWrapper<GdEvent>()
                .eq(GdEvent::getId, eventId).set(GdEvent::getRoundLocked, val));
        return val;
    }

    /** 临时加 1 桌 */
    @Transactional(rollbackFor = Exception.class)
    public GdEventTable addTempTable(Long eventId, Integer roundNo, String sideA, String sideB, String remark) {
        GdEvent e = arrangeService.event(eventId);
        if (Integer.valueOf(1).equals(e.getRoundLocked())) throw new BizException("当前轮桌次已锁定，请先解除锁定");
        int r = roundNo == null || roundNo < 1 ? Math.max(1, nz(e.getCurrentRound())) : roundNo;
        List<GdEventTable> exist = arrangeService.tables(eventId, r);
        int nextNo = exist.stream().mapToInt(GdEventTable::getTableNo).max().orElse(0) + 1;
        GdEventTable t = new GdEventTable();
        t.setEventId(eventId);
        t.setRoundNo(r);
        t.setTableNo(nextNo);
        t.setSideA(sideA == null ? "" : sideA.trim());
        t.setSideB(sideB == null || sideB.isBlank() ? null : sideB.trim());
        t.setStatus(t.getSideB() == null ? EventArrangeService.T_BYE : EventArrangeService.T_WAIT);
        t.setRemark(remark == null || remark.isBlank() ? "临时加桌" : remark);
        t.setPenaltyA(0); t.setPenaltyB(0);
        t.setAdjPointA(BigDecimal.ZERO); t.setAdjPointB(BigDecimal.ZERO);
        t.setAdjNetA(0); t.setAdjNetB(0); t.setLocked(0);
        tableMapper.insert(t);
        if (nz(e.getCurrentRound()) < r) {
            eventMapper.update(null, new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, eventId).set(GdEvent::getCurrentRound, r).set(GdEvent::getStatus, 1));
        }
        return t;
    }

    /** 删除未锁定桌次 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteTempTable(Long tableId) {
        GdEventTable t = tableMapper.selectById(tableId);
        if (t == null) throw new BizException("桌次不存在");
        GdEvent e = arrangeService.event(t.getEventId());
        if (Integer.valueOf(1).equals(e.getRoundLocked())) throw new BizException("当前轮桌次已锁定，请先解除锁定");
        if (Integer.valueOf(1).equals(t.getLocked())) throw new BizException("该桌成绩已锁定，请先解锁");
        tableMapper.deleteById(tableId);
    }

    /** 专业单桌录分与判罚（支持 2~A+ 级数、8 种判罚状态、弃权/轮空自动 6:2、奖惩微调、锁定） */
    @Transactional(rollbackFor = Exception.class)
    public GdEventTable proJudge(Long tableId, List<Map<String, Object>> deals, Integer scoreA, Integer scoreB,
                                 String levelA, String levelB, Integer penaltyA, Integer penaltyB,
                                 BigDecimal adjPointA, BigDecimal adjPointB, Integer adjNetA, Integer adjNetB,
                                 Boolean lock, String remark, String operator) {
        GdEventTable t = tableMapper.selectById(tableId);
        if (t == null) throw new BizException("对阵桌不存在");
        int penA = penaltyA == null ? 0 : penaltyA;
        int penB = penaltyB == null ? 0 : penaltyB;
        if (Integer.valueOf(1).equals(t.getLocked()) && !Boolean.FALSE.equals(lock) && t.getStatus() == EventArrangeService.T_CONFIRMED) {
            throw new BizException("该桌成绩已锁定，请先点击“解锁成绩”再修改");
        }

        int sa, sb;
        // 弃权(2)/判负(1)/取消资格(6)自动记 6:2（对手胜）
        if ((penA == 1 || penA == 2 || penA == 6) && penB == 0) {
            sa = scoreA != null ? scoreA : 2;
            sb = scoreB != null ? scoreB : 6;
            if (levelA == null || levelA.isBlank()) levelA = "2";
            if (levelB == null || levelB.isBlank()) levelB = "6";
        } else if ((penB == 1 || penB == 2 || penB == 6) && penA == 0) {
            sa = scoreA != null ? scoreA : 6;
            sb = scoreB != null ? scoreB : 2;
            if (levelA == null || levelA.isBlank()) levelA = "6";
            if (levelB == null || levelB.isBlank()) levelB = "2";
        } else if (deals != null && !deals.isEmpty()) {
            int[] sc = arrangeService.compute(deals);
            sa = sc[0]; sb = sc[1];
            try { t.setDeals(objectMapper.writeValueAsString(deals)); } catch (Exception ex) { throw new BizException("成绩格式错误"); }
        } else if (scoreA != null && scoreB != null && scoreA >= 0 && scoreB >= 0) {
            sa = scoreA; sb = scoreB;
        } else if (levelA != null && !levelA.isBlank() && levelB != null && !levelB.isBlank()) {
            sa = levelToScore(levelA);
            sb = levelToScore(levelB);
        } else {
            throw new BizException("请录入逐副结果、双方级数或小分");
        }

        t.setScoreA(sa); t.setScoreB(sb);
        t.setPointA(sa > sb ? 2 : sa == sb ? 1 : 0);
        t.setPointB(sb > sa ? 2 : sa == sb ? 1 : 0);
        t.setLevelA(levelA); t.setLevelB(levelB);
        t.setPenaltyA(penA); t.setPenaltyB(penB);
        t.setAdjPointA(adjPointA == null ? BigDecimal.ZERO : adjPointA);
        t.setAdjPointB(adjPointB == null ? BigDecimal.ZERO : adjPointB);
        t.setAdjNetA(adjNetA == null ? 0 : adjNetA);
        t.setAdjNetB(adjNetB == null ? 0 : adjNetB);
        t.setLocked(Boolean.FALSE.equals(lock) ? 0 : 1);
        t.setStatus(EventArrangeService.T_CONFIRMED);
        t.setConfirmTime(LocalDateTime.now());
        String pTag = "";
        if (penA > 0) pTag += "[A:" + PENALTY_NAMES.getOrDefault(penA, "异常") + "]";
        if (penB > 0) pTag += "[B:" + PENALTY_NAMES.getOrDefault(penB, "异常") + "]";
        t.setRemark(("裁判录入（" + operator + "）" + pTag + (remark == null || remark.isBlank() ? "" : "：" + remark)));
        if (t.getRemark().length() > 250) t.setRemark(t.getRemark().substring(0, 250));
        tableMapper.updateById(t);
        return t;
    }

    /** 解锁单桌成绩 */
    public void unlockTable(Long tableId) {
        GdEventTable t = tableMapper.selectById(tableId);
        if (t == null) throw new BizException("对阵桌不存在");
        tableMapper.update(null, new LambdaUpdateWrapper<GdEventTable>()
                .eq(GdEventTable::getId, tableId).set(GdEventTable::getLocked, 0));
    }

    /** 个人报名者自动配对组队（队伍赛：random 随机配对 / order 按报名顺序配对） */
    @Transactional(rollbackFor = Exception.class)
    public int autoPairSingles(Long eventId, String mode) {
        GdEvent e = arrangeService.event(eventId);
        if (arrangeService.individual(e)) throw new BizException("当前赛事为个人赛，无需组队配对");
        if (nz(e.getCurrentRound()) > 0) throw new BizException("赛事已开始编排，不能自动配对");
        List<GdEventSignup> singles = signupMapper.selectList(new LambdaQueryWrapper<GdEventSignup>()
                .eq(GdEventSignup::getEventId, eventId)
                .eq(GdEventSignup::getStatus, 0)
                .isNull(GdEventSignup::getPartnerId)
                .orderByAsc(GdEventSignup::getId));
        if (singles.size() < 2) throw new BizException("当前单人未组队报名不足 2 人");
        if ("random".equalsIgnoreCase(mode)) Collections.shuffle(singles, RND);
        int pairs = 0;
        for (int i = 0; i + 1 < singles.size(); i += 2) {
            GdEventSignup a = singles.get(i), b = singles.get(i + 1);
            signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                    .eq(GdEventSignup::getId, a.getId())
                    .set(GdEventSignup::getPartnerId, b.getMemberId())
                    .set(GdEventSignup::getPartnerStatus, 2));
            signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                    .eq(GdEventSignup::getId, b.getId())
                    .set(GdEventSignup::getStatus, 1));
            pairs++;
        }
        return pairs;
    }

    /** 报名检录：批量/单条签到切换 */
    @Transactional(rollbackFor = Exception.class)
    public int batchCheckin(Long eventId, List<Long> signupIds, boolean checkedIn) {
        if (signupIds == null || signupIds.isEmpty()) return 0;
        return signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                .eq(GdEventSignup::getEventId, eventId)
                .in(GdEventSignup::getId, signupIds)
                .eq(GdEventSignup::getStatus, 0)
                .set(GdEventSignup::getCheckedIn, checkedIn ? 1 : 0)
                .set(GdEventSignup::getCheckinTime, checkedIn ? LocalDateTime.now() : null));
    }

    /** 全部签到 / 取消全部签到 */
    @Transactional(rollbackFor = Exception.class)
    public int allCheckin(Long eventId, boolean checkedIn) {
        return signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                .eq(GdEventSignup::getEventId, eventId)
                .eq(GdEventSignup::getStatus, 0)
                .set(GdEventSignup::getCheckedIn, checkedIn ? 1 : 0)
                .set(GdEventSignup::getCheckinTime, checkedIn ? LocalDateTime.now() : null));
    }

    /** 查询重名 & 查询段位/蛋位ID 重复 */
    public Map<String, Object> findDuplicates(Long eventId) {
        List<GdEventSignup> list = arrangeService.entries(eventId);
        Set<Long> mids = list.stream().map(GdEventSignup::getMemberId).collect(Collectors.toSet());
        Map<Long, GdMember> mm = mids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        Map<String, List<Map<String, Object>>> byName = new LinkedHashMap<>();
        Map<String, List<Map<String, Object>>> byCert = new LinkedHashMap<>();
        for (GdEventSignup s : list) {
            GdMember m = mm.get(s.getMemberId());
            String nm = m != null && m.getRealName() != null && !m.getRealName().isBlank()
                    ? m.getRealName() : (m != null ? m.getNickname() : "选手" + s.getMemberId());
            Map<String, Object> item = Map.of(
                    "signupId", s.getId(), "fixedNo", s.getFixedNo() == null ? "" : s.getFixedNo(),
                    "name", nm, "phone", maskPhone(s.getPhone()),
                    "unitName", s.getUnitName() == null ? "" : s.getUnitName(),
                    "rankCertNo", s.getRankCertNo() == null ? "" : s.getRankCertNo()
            );
            byName.computeIfAbsent(nm.trim(), k -> new ArrayList<>()).add(item);
            if (s.getRankCertNo() != null && !s.getRankCertNo().isBlank()) {
                byCert.computeIfAbsent(s.getRankCertNo().trim().toUpperCase(), k -> new ArrayList<>()).add(item);
            }
        }
        List<Map<String, Object>> dupNames = byName.entrySet().stream().filter(x -> x.getValue().size() > 1)
                .map(x -> Map.<String, Object>of("key", x.getKey(), "count", x.getValue().size(), "rows", x.getValue())).toList();
        List<Map<String, Object>> dupCerts = byCert.entrySet().stream().filter(x -> x.getValue().size() > 1)
                .map(x -> Map.<String, Object>of("key", x.getKey(), "count", x.getValue().size(), "rows", x.getValue())).toList();
        return Map.of("dupNames", dupNames, "dupCerts", dupCerts, "totalEntries", list.size());
    }

    /** 签到投屏实时状态墙数据（10s 自动轮询，公开脱敏） */
    public Map<String, Object> checkinWall(Long eventId) {
        GdEvent e = arrangeService.event(eventId);
        List<GdEventSignup> list = arrangeService.entries(eventId);
        Map<Long, String> nm = arrangeService.names(e, list);
        long signed = 0, teams = 0;
        List<Map<String, Object>> tiles = new ArrayList<>();
        for (GdEventSignup s : list) {
            boolean ok = Integer.valueOf(1).equals(s.getCheckedIn());
            if (ok) signed++;
            if (s.getPartnerId() != null && Integer.valueOf(2).equals(s.getPartnerStatus())) teams++;
            Map<String, Object> t = new LinkedHashMap<>();
            t.put("id", s.getId());
            t.put("fixedNo", s.getFixedNo() == null ? ("SC" + String.format("%03d", s.getId())) : s.getFixedNo());
            t.put("name", nm.getOrDefault(s.getId(), "选手" + s.getMemberId()));
            t.put("unitName", s.getUnitName() == null ? "" : s.getUnitName());
            t.put("phone", maskPhone(s.getPhone()));
            t.put("checkedIn", ok ? 1 : 0);
            t.put("checkinTime", s.getCheckinTime());
            t.put("teamMode", s.getPartnerId() != null && Integer.valueOf(2).equals(s.getPartnerStatus()));
            tiles.add(t);
        }
        int total = list.size();
        double rate = total == 0 ? 0.0 : Math.round(signed * 1000.0 / total) / 10.0;
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("eventId", eventId);
        res.put("eventName", e.getName());
        res.put("total", total);
        res.put("checkedIn", signed);
        res.put("unchecked", total - signed);
        res.put("teams", teams);
        res.put("singles", total - teams);
        res.put("rate", rate);
        res.put("tiles", tiles);
        return res;
    }

    /** 从历史赛事一键拉取工作人员 */
    @Transactional(rollbackFor = Exception.class)
    public int pullWorkers(Long targetEventId, Long fromEventId) {
        if (targetEventId.equals(fromEventId)) throw new BizException("不能从同一场赛事拉取");
        arrangeService.event(targetEventId);
        List<GdEventWorker> src = workerMapper.selectList(new LambdaQueryWrapper<GdEventWorker>()
                .eq(GdEventWorker::getEventId, fromEventId).orderByAsc(GdEventWorker::getSort));
        if (src.isEmpty()) throw new BizException("来源赛事暂无工作人员记录");
        Set<String> existPhones = workerMapper.selectList(new LambdaQueryWrapper<GdEventWorker>()
                        .eq(GdEventWorker::getEventId, targetEventId))
                .stream().map(w -> w.getName() + "|" + (w.getPhone() == null ? "" : w.getPhone())).collect(Collectors.toSet());
        int added = 0;
        for (GdEventWorker w : src) {
            String key = w.getName() + "|" + (w.getPhone() == null ? "" : w.getPhone());
            if (existPhones.contains(key)) continue;
            GdEventWorker nw = new GdEventWorker();
            nw.setEventId(targetEventId);
            nw.setMemberId(w.getMemberId());
            nw.setName(w.getName());
            nw.setPhone(w.getPhone());
            nw.setWorkType(w.getWorkType());
            nw.setCity(w.getCity());
            nw.setStartTable(w.getStartTable());
            nw.setEndTable(w.getEndTable());
            nw.setSort(w.getSort());
            nw.setRemark(w.getRemark());
            workerMapper.insert(nw);
            added++;
        }
        return added;
    }

    /** 现场抽奖大屏数据（自动汇总已签到选手 + 工作人员池） */
    public Map<String, Object> lotteryData(Long eventId) {
        GdEvent e = arrangeService.event(eventId);
        List<GdEventLotteryItem> items = lotteryItemMapper.selectList(new LambdaQueryWrapper<GdEventLotteryItem>()
                .eq(GdEventLotteryItem::getEventId, eventId).orderByAsc(GdEventLotteryItem::getSort, GdEventLotteryItem::getId));
        List<GdEventLotteryLog> logs = lotteryLogMapper.selectList(new LambdaQueryWrapper<GdEventLotteryLog>()
                .eq(GdEventLotteryLog::getEventId, eventId).orderByDesc(GdEventLotteryLog::getId));
        List<Map<String, Object>> candidates = buildLotteryPool(e, 3, logs);
        long playerCnt = candidates.stream().filter(c -> "选手".equals(c.get("role"))).count();
        long workerCnt = candidates.stream().filter(c -> "工作人员".equals(c.get("role"))).count();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("eventName", e.getName());
        m.put("items", items);
        m.put("logs", logs);
        m.put("candidateCount", candidates.size());
        m.put("playerPoolCount", playerCnt);
        m.put("workerPoolCount", workerCnt);
        m.put("candidates", candidates);
        return m;
    }

    /** 执行现场随机抽奖（不重复中奖） */
    @Transactional(rollbackFor = Exception.class)
    public List<GdEventLotteryLog> drawLottery(Long eventId, Long itemId, int count) {
        GdEvent e = arrangeService.event(eventId);
        GdEventLotteryItem item = lotteryItemMapper.selectById(itemId);
        if (item == null || !eventId.equals(item.getEventId())) throw new BizException("奖项不存在");
        int remain = nz(item.getTotalQty()) - nz(item.getDrawnQty());
        if (remain <= 0) throw new BizException("该奖项已全部抽完");
        int n = Math.min(Math.max(1, count), remain);
        List<GdEventLotteryLog> existing = lotteryLogMapper.selectList(new LambdaQueryWrapper<GdEventLotteryLog>()
                .eq(GdEventLotteryLog::getEventId, eventId));
        List<Map<String, Object>> pool = buildLotteryPool(e, item.getPoolScope() == null ? 1 : item.getPoolScope(), existing);
        if (pool.isEmpty()) throw new BizException("奖池中已无可抽取的候选人（请先完成现场签到）");
        Collections.shuffle(pool, RND);
        int actual = Math.min(n, pool.size());
        List<GdEventLotteryLog> winners = new ArrayList<>();
        for (int i = 0; i < actual; i++) {
            Map<String, Object> c = pool.get(i);
            GdEventLotteryLog lg = new GdEventLotteryLog();
            lg.setEventId(eventId);
            lg.setItemId(item.getId());
            lg.setItemTitle(item.getTitle());
            lg.setPrizeName(item.getPrizeName());
            lg.setMemberId((Long) c.get("memberId"));
            lg.setWinnerName(String.valueOf(c.get("name")));
            lg.setWinnerPhone(String.valueOf(c.get("phone")));
            lg.setWinnerRole(String.valueOf(c.get("role")));
            lg.setUnitName(String.valueOf(c.get("unitName")));
            lotteryLogMapper.insert(lg);
            winners.add(lg);
        }
        lotteryItemMapper.update(null, new LambdaUpdateWrapper<GdEventLotteryItem>()
                .eq(GdEventLotteryItem::getId, item.getId())
                .setSql("drawn_qty = drawn_qty + " + actual));
        return winners;
    }

    private List<Map<String, Object>> buildLotteryPool(GdEvent e, int scope, List<GdEventLotteryLog> won) {
        Set<String> wonKeys = won.stream().map(x -> x.getWinnerName() + "|" + (x.getWinnerPhone() == null ? "" : x.getWinnerPhone())).collect(Collectors.toSet());
        List<Map<String, Object>> pool = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (scope == 1 || scope == 3) {
            List<GdEventSignup> entries = arrangeService.entries(e.getId());
            Map<Long, String> nm = arrangeService.names(e, entries);
            for (GdEventSignup s : entries) {
                if (!Integer.valueOf(1).equals(s.getCheckedIn())) continue;
                String name = nm.getOrDefault(s.getId(), "选手" + s.getMemberId());
                String phone = maskPhone(s.getPhone());
                String k = name + "|" + phone;
                if (wonKeys.contains(k) || !seen.add(k)) continue;
                Map<String, Object> c = new LinkedHashMap<>();
                c.put("memberId", s.getMemberId()); c.put("name", name); c.put("phone", phone);
                c.put("role", "选手"); c.put("unitName", s.getUnitName() == null ? "" : s.getUnitName());
                pool.add(c);
            }
        }
        if (scope == 2 || scope == 3) {
            List<GdEventWorker> ws = workerMapper.selectList(new LambdaQueryWrapper<GdEventWorker>().eq(GdEventWorker::getEventId, e.getId()));
            for (GdEventWorker w : ws) {
                String phone = maskPhone(w.getPhone());
                String k = w.getName() + "|" + phone;
                if (wonKeys.contains(k) || !seen.add(k)) continue;
                Map<String, Object> c = new LinkedHashMap<>();
                c.put("memberId", w.getMemberId()); c.put("name", w.getName()); c.put("phone", phone);
                c.put("role", "工作人员"); c.put("unitName", w.getCity() == null ? "赛事组委会" : w.getCity());
                pool.add(c);
            }
        }
        return pool;
    }

    public static int levelToScore(String lv) {
        int idx = LEVELS.indexOf(lv.trim().toUpperCase());
        return idx < 0 ? 2 : idx + 2; // 2->2 ... A->14, A+->15
    }

    public static String maskPhone(String p) {
        if (p == null || p.length() < 7) return p == null ? "" : p;
        return p.substring(0, 3) + "****" + p.substring(p.length() - 4);
    }

    private static double numVal(Object o) { return o instanceof Number n ? n.doubleValue() : 0.0; }
    private static int nz(Integer v) { return v == null ? 0 : v; }
    private static double round1(double v) { return BigDecimal.valueOf(v).setScale(1, RoundingMode.HALF_UP).doubleValue(); }
}
