package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 牌友社交：局后战绩登记、局后互评、个人主页、关注/好友、常约牌友、邀请牌友。
 * 规则参数：gd.record.*（战绩积分与每日上限）、gd.review.days（互评期限）。
 */
@Service
@RequiredArgsConstructor
public class SocialService {
    public static final int R_WIN = 1, R_LOSE = 2, R_DRAW = 3;
    private final GdMatchMapper matchMapper;
    private final GdMatchMemberMapper mmMapper;
    private final GdMemberMapper memberMapper;
    private final GdMatchReviewMapper reviewMapper;
    private final GdMemberFollowMapper followMapper;
    private final GdPointLogMapper pointLogMapper;
    private final GdMessageMapper messageMapper;
    private final MemberBizService memberBizService;
    private final NotifyService notifyService;
    private final ConfigService configService;
    private final BeanService beanService;

    @Data
    public static class ResultItem { private Long memberId; private Integer result; }

    @Data
    public static class ReviewBody { private Long targetId; private Integer punctual; private Integer manner; private Integer skill; private List<String> tags; private String content; }

    private int cfg(String key, int def) { return (int) configService.getLong(key, def); }

    public Map<String, Object> rules() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("win", cfg("gd.record.win", 3));
        r.put("draw", cfg("gd.record.draw", 1));
        r.put("lose", cfg("gd.record.lose", 0));
        r.put("dailyCap", cfg("gd.record.dailyCap", 30));
        r.put("recordHours", cfg("gd.credit.markHours", 48));
        r.put("reviewDays", cfg("gd.review.days", 7));
        return r;
    }

    private GdMatch match(Long id) {
        GdMatch m = matchMapper.selectById(id);
        if (m == null) throw new BizException("约局不存在");
        return m;
    }

    private List<GdMatchMember> active(Long matchId) {
        return mmMapper.selectList(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, matchId).eq(GdMatchMember::getStatus, 0));
    }

    /* ======================= 战绩 ======================= */

    /** 发起人登记本局战绩（开局后、期限内一次性登记），胜/平获得积分并计入段位 */
    @Transactional(rollbackFor = Exception.class)
    public int recordResults(Long matchId, Long operatorId, List<ResultItem> items) {
        GdMatch m = match(matchId);
        if (!operatorId.equals(m.getCreatorId())) throw new BizException(403, "只有发起人可以登记战绩");
        if (m.getStatus() == MatchBizService.CANCELED) throw new BizException("约局已取消");
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(m.getStartTime())) throw new BizException("开局后才能登记战绩");
        int hours = cfg("gd.credit.markHours", 48);
        if (now.isAfter(m.getStartTime().plusHours(hours))) throw new BizException("已超过开局后 " + hours + " 小时，不能再登记战绩");
        if (items == null || items.isEmpty()) throw new BizException("请填写战绩");
        Map<Long, GdMatchMember> mm = active(matchId).stream().collect(Collectors.toMap(GdMatchMember::getMemberId, x -> x, (a, b) -> a));
        if (mm.values().stream().anyMatch(x -> x.getResult() != null && x.getResult() > 0)) throw new BizException("本局战绩已登记，如有错误请联系客服");
        Map<Long, Integer> res = new LinkedHashMap<>();
        for (ResultItem it : items) {
            GdMatchMember x = mm.get(it.getMemberId());
            if (x == null) throw new BizException("会员 " + it.getMemberId() + " 未参加本局");
            if (Integer.valueOf(2).equals(x.getAttend())) continue; // 未到场者不计战绩
            if (it.getResult() == null || it.getResult() < R_WIN || it.getResult() > R_DRAW) throw new BizException("战绩只能是胜、负或平");
            res.put(it.getMemberId(), it.getResult());
        }
        if (res.size() < 2) throw new BizException("至少登记 2 位到场成员的战绩");
        boolean allDraw = res.values().stream().allMatch(v -> v == R_DRAW);
        if (!allDraw && res.values().stream().noneMatch(v -> v == R_WIN)) throw new BizException("请至少登记一位获胜者（或全部为平）");
        if (!allDraw && res.values().stream().noneMatch(v -> v == R_LOSE)) throw new BizException("有胜方就应有负方，请检查");
        int cap = cfg("gd.record.dailyCap", 30);
        String[] label = {"", "胜", "负", "平"};
        for (Map.Entry<Long, Integer> e : res.entrySet()) {
            Long mid = e.getKey();
            int want = e.getValue() == R_WIN ? cfg("gd.record.win", 3) : e.getValue() == R_DRAW ? cfg("gd.record.draw", 1) : cfg("gd.record.lose", 0);
            int pts = Math.max(0, Math.min(want, cap - todayMatchPoints(mid)));
            GdMatchMember x = mm.get(mid);
            x.setResult(e.getValue());
            x.setResultPoints(pts);
            mmMapper.updateById(x);
            String r = "约局【" + m.getTitle() + "】" + label[e.getValue()];
            if (pts > 0) memberBizService.addPoints(mid, pts, MemberBizService.POINT_MATCH, matchId, r);
            beanService.complete(mid, "MATCH", matchId, m.getTitle());
            notifyService.send(mid, NotifyService.TYPE_MATCH_FULL, "约局战绩已登记", r + (pts > 0 ? "，积分 +" + pts : want > 0 ? "（今日约局积分已达上限）" : "")
                    + "。快去给牌友打个分吧！", matchId, false);
        }
        return res.size();
    }

    private int todayMatchPoints(Long memberId) {
        return pointLogMapper.selectList(new LambdaQueryWrapper<GdPointLog>().eq(GdPointLog::getMemberId, memberId)
                        .eq(GdPointLog::getSourceType, MemberBizService.POINT_MATCH).ge(GdPointLog::getCreateTime, LocalDate.now().atStartOfDay()))
                .stream().mapToInt(l -> l.getChangePoints() == null ? 0 : Math.max(0, l.getChangePoints())).sum();
    }

    /* ======================= 互评 ======================= */

    /** 局后互评：开局后 N 天内，参与者给同局其他成员打分（守时、牌品、牌技 1-5 星 + 标签），每人每局对同一人只能评一次 */
    @Transactional(rollbackFor = Exception.class)
    public GdMatchReview review(Long matchId, Long reviewerId, ReviewBody b) {
        GdMatch m = match(matchId);
        if (m.getStatus() == MatchBizService.CANCELED) throw new BizException("约局已取消");
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(m.getStartTime())) throw new BizException("开局后才能评价牌友");
        int days = cfg("gd.review.days", 7);
        if (now.isAfter(m.getStartTime().plusDays(days))) throw new BizException("已超过 " + days + " 天评价期");
        if (b.getTargetId() == null || b.getTargetId().equals(reviewerId)) throw new BizException("请选择要评价的牌友");
        Map<Long, GdMatchMember> mm = active(matchId).stream().collect(Collectors.toMap(GdMatchMember::getMemberId, x -> x, (a, c) -> a));
        GdMatchMember me = mm.get(reviewerId);
        if (me == null) throw new BizException(403, "只有本局成员可以评价");
        if (Integer.valueOf(2).equals(me.getAttend())) throw new BizException("您被标记为未到场，不能评价");
        if (!mm.containsKey(b.getTargetId())) throw new BizException("对方未参加本局");
        for (Integer v : new Integer[]{b.getPunctual(), b.getManner(), b.getSkill()})
            if (v == null || v < 1 || v > 5) throw new BizException("请为守时、牌品、牌技各打 1-5 星");
        if (reviewMapper.selectCount(new LambdaQueryWrapper<GdMatchReview>().eq(GdMatchReview::getMatchId, matchId)
                .eq(GdMatchReview::getReviewerId, reviewerId).eq(GdMatchReview::getTargetId, b.getTargetId())) > 0) throw new BizException("您已评价过这位牌友");
        String content = b.getContent() == null ? null : b.getContent().trim();
        if (content != null && content.length() > 100) throw new BizException("评价内容最多 100 字");
        List<String> tags = b.getTags() == null ? List.of() : b.getTags().stream().filter(t -> t != null && !t.isBlank()).distinct().limit(5).toList();
        GdMatchReview r = new GdMatchReview();
        r.setMatchId(matchId); r.setReviewerId(reviewerId); r.setTargetId(b.getTargetId());
        r.setPunctual(b.getPunctual()); r.setManner(b.getManner()); r.setSkill(b.getSkill());
        r.setTags(String.join(",", tags)); r.setContent(content == null || content.isEmpty() ? null : content); r.setStatus(0);
        reviewMapper.insert(r);
        beanService.complete(reviewerId, "REVIEW", r.getId(), null);
        notifyService.send(b.getTargetId(), NotifyService.TYPE_SOCIAL, "收到牌友评价", "有牌友评价了你在【" + m.getTitle() + "】的表现，去个人主页看看吧", b.getTargetId(), false);
        return r;
    }

    public List<Long> reviewedTargets(Long matchId, Long reviewerId) {
        return reviewMapper.selectList(new LambdaQueryWrapper<GdMatchReview>().select(GdMatchReview::getTargetId)
                .eq(GdMatchReview::getMatchId, matchId).eq(GdMatchReview::getReviewerId, reviewerId)).stream().map(GdMatchReview::getTargetId).toList();
    }

    /* ======================= 个人主页 ======================= */

    public Map<String, Object> profile(Long memberId, Long viewerId) {
        GdMember m = memberMapper.selectById(memberId);
        if (m == null || !Integer.valueOf(0).equals(m.getStatus())) throw new BizException("用户不存在");
        boolean self = memberId.equals(viewerId);
        Integer flags = m.getPrivacyFlags();
        boolean hideRecords = !self && PrivacyService.hidden(flags, PrivacyService.RECORDS);
        boolean hideBasic = !self && PrivacyService.hidden(flags, PrivacyService.BASIC);
        boolean hidePhone = !self && PrivacyService.hidden(flags, PrivacyService.PHONE);
        boolean hidePhotos = !self && PrivacyService.hidden(flags, PrivacyService.PHOTOS);
        Map<String, Object> r = new LinkedHashMap<>();
        Map<String, Object> base = new LinkedHashMap<>();
        base.put("id", m.getId()); base.put("nickname", m.getNickname()); base.put("avatar", m.getAvatar());
        base.put("city", hideBasic ? null : m.getCity());
        base.put("gender", hideBasic ? null : m.getGender());
        base.put("phone", hidePhone ? PrivacyService.maskPhone(m.getPhone()) : m.getPhone());
        base.put("rankLevel", hideRecords ? null : m.getRankLevel());
        base.put("points", hideRecords ? null : m.getPoints());
        base.put("creditScore", hideRecords ? null : (m.getCreditScore() == null ? 100 : m.getCreditScore()));
        base.put("matchCount", hideRecords ? null : m.getMatchCount());
        r.put("member", base);
        r.put("recordsHidden", hideRecords);
        r.put("basicHidden", hideBasic);
        r.put("photosHidden", hidePhotos);
        r.put("record", hideRecords ? null : record(memberId));
        List<GdMatchReview> rv = reviewMapper.selectList(new LambdaQueryWrapper<GdMatchReview>().eq(GdMatchReview::getTargetId, memberId).eq(GdMatchReview::getStatus, 0).orderByDesc(GdMatchReview::getId));
        Map<String, Object> rs = new LinkedHashMap<>();
        rs.put("count", rv.size());
        rs.put("punctual", avg(rv, GdMatchReview::getPunctual));
        rs.put("manner", avg(rv, GdMatchReview::getManner));
        rs.put("skill", avg(rv, GdMatchReview::getSkill));
        Map<String, Long> tagCnt = rv.stream().filter(x -> x.getTags() != null && !x.getTags().isBlank()).flatMap(x -> Arrays.stream(x.getTags().split(",")))
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));
        rs.put("tags", tagCnt.entrySet().stream().sorted(Map.Entry.<String, Long>comparingByValue().reversed()).limit(8)
                .map(e -> Map.of("tag", e.getKey(), "count", e.getValue())).toList());
        rs.put("recent", rv.stream().filter(x -> x.getContent() != null).limit(5).map(x -> {
            Map<String, Object> y = new LinkedHashMap<>();
            y.put("content", x.getContent()); y.put("tags", x.getTags()); y.put("time", x.getCreateTime());
            y.put("star", Math.round((x.getPunctual() + x.getManner() + x.getSkill()) / 3.0));
            return y;
        }).toList());
        r.put("reviews", rs);
        r.put("following", followMapper.selectCount(new LambdaQueryWrapper<GdMemberFollow>().eq(GdMemberFollow::getMemberId, memberId)));
        r.put("followers", followMapper.selectCount(new LambdaQueryWrapper<GdMemberFollow>().eq(GdMemberFollow::getFollowId, memberId)));
        r.put("self", self);
        if (viewerId != null && !self) {
            r.put("isFollowing", isFollowing(viewerId, memberId));
            r.put("followsMe", isFollowing(memberId, viewerId));
            r.put("gamesTogether", mmMapper.partners(viewerId, 200).stream().filter(x -> memberId.equals(num(x.get("memberId")))).map(x -> num(x.get("games"))).findFirst().orElse(0L));
        }
        return r;
    }

    public Map<String, Object> record(Long memberId) {
        Map<String, Object> s = mmMapper.stats(memberId);
        long games = num(s.get("games")), wins = num(s.get("wins")), loses = num(s.get("loses")), draws = num(s.get("draws")), noShows = num(s.get("noShows"));
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("games", games); r.put("wins", wins); r.put("loses", loses); r.put("draws", draws);
        long decided = wins + loses + draws;
        r.put("winRate", decided == 0 ? null : Math.round(wins * 1000.0 / decided) / 10.0);
        r.put("attendRate", games == 0 ? null : Math.round((games - noShows) * 1000.0 / games) / 10.0);
        return r;
    }

    private static Double avg(List<GdMatchReview> l, java.util.function.Function<GdMatchReview, Integer> f) {
        return l.isEmpty() ? null : Math.round(l.stream().mapToInt(x -> f.apply(x) == null ? 0 : f.apply(x)).average().orElse(0) * 10) / 10.0;
    }

    public static long num(Object o) { return o == null ? 0 : ((Number) o).longValue(); }

    /* ======================= 关注 / 好友 ======================= */

    public boolean isFollowing(Long a, Long b) {
        return followMapper.selectCount(new LambdaQueryWrapper<GdMemberFollow>().eq(GdMemberFollow::getMemberId, a).eq(GdMemberFollow::getFollowId, b)) > 0;
    }

    public Set<Long> followingIds(Long memberId) {
        return followMapper.selectList(new LambdaQueryWrapper<GdMemberFollow>().eq(GdMemberFollow::getMemberId, memberId))
                .stream().map(GdMemberFollow::getFollowId).collect(Collectors.toSet());
    }

    public Set<Long> followerIds(Long memberId) {
        return followMapper.selectList(new LambdaQueryWrapper<GdMemberFollow>().eq(GdMemberFollow::getFollowId, memberId))
                .stream().map(GdMemberFollow::getMemberId).collect(Collectors.toSet());
    }

    public boolean isFriend(Long a, Long b) { return isFollowing(a, b) && isFollowing(b, a); }

    /** 关注 / 取消关注，返回是否互相关注 */
    @Transactional(rollbackFor = Exception.class)
    public boolean follow(Long memberId, Long targetId, boolean on) {
        if (targetId == null || targetId.equals(memberId)) throw new BizException("不能关注自己");
        GdMember t = memberMapper.selectById(targetId);
        if (t == null) throw new BizException("用户不存在");
        boolean exist = isFollowing(memberId, targetId);
        if (on && !exist) {
            if (followMapper.selectCount(new LambdaQueryWrapper<GdMemberFollow>().eq(GdMemberFollow::getMemberId, memberId)) >= cfg("gd.follow.max", 500))
                throw new BizException("关注人数已达上限");
            GdMemberFollow f = new GdMemberFollow();
            f.setMemberId(memberId); f.setFollowId(targetId);
            followMapper.insert(f);
            GdMember me = memberMapper.selectById(memberId);
            boolean mutual = isFollowing(targetId, memberId);
            notifyService.send(targetId, NotifyService.TYPE_SOCIAL, mutual ? "你们已成为牌友" : "新的关注",
                    (me == null ? "有人" : me.getNickname()) + (mutual ? " 回关了你，你们已互为牌友，可以一键邀请对方约局" : " 关注了你"), memberId, false);
        } else if (!on && exist) {
            followMapper.delete(new LambdaQueryWrapper<GdMemberFollow>().eq(GdMemberFollow::getMemberId, memberId).eq(GdMemberFollow::getFollowId, targetId));
        }
        return on && isFollowing(targetId, memberId);
    }

    /**
     * 牌友列表：type = friends 互相关注 / following 我关注的 / followers 关注我的 / partners 常约牌友（同局次数排序）
     */
    public List<Map<String, Object>> friends(Long memberId, String type) {
        Set<Long> following = followingIds(memberId), followers = followerIds(memberId);
        Map<Long, Long> games = new HashMap<>();
        mmMapper.partners(memberId, 200).forEach(x -> games.put(num(x.get("memberId")), num(x.get("games"))));
        List<Long> ids;
        switch (type == null ? "friends" : type) {
            case "following" -> ids = new ArrayList<>(following);
            case "followers" -> ids = new ArrayList<>(followers);
            case "partners" -> ids = games.keySet().stream().sorted((a, b) -> Long.compare(games.get(b), games.get(a))).limit(30).toList();
            default -> ids = following.stream().filter(followers::contains).toList();
        }
        if (ids.isEmpty()) return new ArrayList<>();
        Map<Long, GdMember> mem = memberMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Long id : ids) {
            GdMember x = mem.get(id);
            if (x == null || !Integer.valueOf(0).equals(x.getStatus())) continue;
            boolean hr = PrivacyService.hidden(x.getPrivacyFlags(), PrivacyService.RECORDS);
            Map<String, Object> y = new LinkedHashMap<>();
            y.put("id", id); y.put("nickname", x.getNickname()); y.put("avatar", x.getAvatar());
            y.put("rankLevel", hr ? null : x.getRankLevel());
            y.put("creditScore", hr ? null : (x.getCreditScore() == null ? 100 : x.getCreditScore()));
            y.put("recordsHidden", hr);
            y.put("isFollowing", following.contains(id)); y.put("followsMe", followers.contains(id));
            y.put("games", games.getOrDefault(id, 0L));
            out.add(y);
        }
        if (!"partners".equals(type)) out.sort((a, b) -> Long.compare((Long) b.get("games"), (Long) a.get("games")));
        return out;
    }

    /** 可邀请的牌友：好友 + 我关注的 + 常约牌友，标注是否已在局中/已邀请 */
    public List<Map<String, Object>> invitable(Long matchId, Long memberId) {
        Set<Long> joined = active(matchId).stream().map(GdMatchMember::getMemberId).collect(Collectors.toSet());
        Set<Long> invited = invitedIds(matchId);
        Map<Long, Map<String, Object>> merged = new LinkedHashMap<>();
        for (String t : new String[]{"friends", "partners", "following"}) for (Map<String, Object> x : friends(memberId, t)) merged.putIfAbsent((Long) x.get("id"), x);
        List<Map<String, Object>> out = new ArrayList<>(merged.values());
        out.forEach(x -> { x.put("joined", joined.contains(x.get("id"))); x.put("invited", invited.contains(x.get("id"))); });
        return out;
    }

    private Set<Long> invitedIds(Long matchId) {
        return messageMapper.selectList(new LambdaQueryWrapper<GdMessage>().select(GdMessage::getMemberId).eq(GdMessage::getMsgType, NotifyService.TYPE_MATCH_FULL)
                .eq(GdMessage::getBizId, matchId).eq(GdMessage::getTitle, "牌友邀请你约局")).stream().map(GdMessage::getMemberId).collect(Collectors.toSet());
    }

    /** 一键邀请牌友：仅局内成员可邀请，对象须为我关注的人或常约牌友，同一约局对同一人只发一次 */
    public int invite(Long matchId, Long memberId, List<Long> targets) {
        GdMatch m = match(matchId);
        if (m.getStatus() != MatchBizService.RECRUITING) throw new BizException("约局已停止招募");
        if (m.getStartTime().isBefore(LocalDateTime.now())) throw new BizException("约局已开始");
        Set<Long> joined = active(matchId).stream().map(GdMatchMember::getMemberId).collect(Collectors.toSet());
        if (!joined.contains(memberId)) throw new BizException(403, "报名后才能邀请牌友");
        if (targets == null || targets.isEmpty()) throw new BizException("请选择要邀请的牌友");
        if (targets.size() > 20) throw new BizException("一次最多邀请 20 位牌友");
        Set<Long> allowed = new HashSet<>(followingIds(memberId));
        mmMapper.partners(memberId, 200).forEach(x -> allowed.add(num(x.get("memberId"))));
        Set<Long> invited = invitedIds(matchId);
        GdMember me = memberMapper.selectById(memberId);
        int n = 0;
        for (Long t : new LinkedHashSet<>(targets)) {
            if (!allowed.contains(t) || joined.contains(t) || invited.contains(t)) continue;
            notifyService.send(t, NotifyService.TYPE_MATCH_FULL, "牌友邀请你约局", (me == null ? "牌友" : me.getNickname()) + " 邀请你参加【" + m.getTitle() + "】（"
                    + m.getStartTime().format(java.time.format.DateTimeFormatter.ofPattern("MM月dd日 HH:mm")) + "），还差 " + (m.getMaxPlayers() - m.getJoinedCount()) + " 人", matchId, true);
            n++;
        }
        if (n == 0) throw new BizException("所选牌友都已在局中或已邀请过");
        return n;
    }
}
