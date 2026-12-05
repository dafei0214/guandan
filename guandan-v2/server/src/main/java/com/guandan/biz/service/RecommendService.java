package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 约局推荐：在未来 7 天招募中的约局里，按 距离、常约时段、段位接近、牌友已报名、即将成局、开局临近 综合打分，
 * 并给出可读的推荐理由。游客或无历史记录时退化为“距离 + 晚间/周末 + 即将成局”。
 */
@Service
@RequiredArgsConstructor
public class RecommendService {
    private final GdMatchMapper matchMapper;
    private final GdMatchMemberMapper mmMapper;
    private final GdMemberMapper memberMapper;
    private final GdBaseMapper baseMapper;
    private final SocialService socialService;
    private final NameHelper nameHelper;
    private final ConfigService configService;

    public static Double distance(GdBase b, BigDecimal lng, BigDecimal lat) {
        if (b == null || lng == null || lat == null || b.getLongitude() == null || b.getLatitude() == null) return null;
        double dLat = Math.toRadians(b.getLatitude().doubleValue() - lat.doubleValue());
        double dLng = Math.toRadians(b.getLongitude().doubleValue() - lng.doubleValue());
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat.doubleValue()))
                * Math.cos(Math.toRadians(b.getLatitude().doubleValue())) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        return Math.round(6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10) / 10.0;
    }

    private Map<Long, GdBase> bases(Collection<GdMatch> list) {
        Set<Long> ids = list.stream().map(GdMatch::getBaseId).filter(Objects::nonNull).collect(Collectors.toSet());
        return ids.isEmpty() ? Map.of() : baseMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(GdBase::getId, x -> x));
    }

    /** 首页“附近即将开局”：N 小时内开局、仍在招募的约局，有定位按距离排序，否则按开局时间 */
    public List<GdMatch> nearby(BigDecimal lng, BigDecimal lat, int limit) {
        int hours = (int) configService.getLong("gd.recommend.nearbyHours", 24);
        LocalDateTime now = LocalDateTime.now();
        List<GdMatch> list = matchMapper.selectList(new LambdaQueryWrapper<GdMatch>().eq(GdMatch::getStatus, MatchBizService.RECRUITING)
                .gt(GdMatch::getStartTime, now).le(GdMatch::getStartTime, now.plusHours(hours)).orderByAsc(GdMatch::getStartTime).last("limit 100"));
        Map<Long, GdBase> bs = bases(list);
        list.forEach(m -> m.setDistance(distance(bs.get(m.getBaseId()), lng, lat)));
        list.sort(Comparator.comparing((GdMatch m) -> m.getDistance() == null ? Double.MAX_VALUE : m.getDistance()).thenComparing(GdMatch::getStartTime));
        List<GdMatch> out = new ArrayList<>(list.subList(0, Math.min(limit, list.size())));
        fill(out);
        return out;
    }

    public List<GdMatch> recommend(Long memberId, BigDecimal lng, BigDecimal lat, int limit) {
        LocalDateTime now = LocalDateTime.now();
        List<GdMatch> cand = matchMapper.selectList(new LambdaQueryWrapper<GdMatch>().eq(GdMatch::getStatus, MatchBizService.RECRUITING)
                .gt(GdMatch::getStartTime, now).le(GdMatch::getStartTime, now.plusDays(7)).apply("joined_count < max_players")
                .orderByAsc(GdMatch::getStartTime).last("limit 300"));
        if (cand.isEmpty()) return cand;
        Set<Long> matchIds = cand.stream().map(GdMatch::getId).collect(Collectors.toSet());
        Map<Long, List<Long>> players = new HashMap<>();
        mmMapper.selectList(new LambdaQueryWrapper<GdMatchMember>().in(GdMatchMember::getMatchId, matchIds).eq(GdMatchMember::getStatus, 0))
                .forEach(x -> players.computeIfAbsent(x.getMatchId(), k -> new ArrayList<>()).add(x.getMemberId()));
        Set<Long> pids = players.values().stream().flatMap(List::stream).collect(Collectors.toSet());
        if (memberId != null) pids.add(memberId);
        Map<Long, GdMember> mem = pids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(pids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        GdMember me = memberId == null ? null : mem.get(memberId);
        int myRank = me == null || me.getRankLevel() == null ? 0 : me.getRankLevel();

        // 常约时段：近 30 次参与约局的开局小时分布
        Map<Integer, Long> hourPref = new HashMap<>();
        boolean weekendFan = false;
        Map<Long, Long> pals = new HashMap<>();
        if (me != null) {
            List<Long> mine = mmMapper.selectList(new LambdaQueryWrapper<GdMatchMember>().select(GdMatchMember::getMatchId).eq(GdMatchMember::getMemberId, memberId)
                    .eq(GdMatchMember::getStatus, 0).orderByDesc(GdMatchMember::getId).last("limit 30")).stream().map(GdMatchMember::getMatchId).toList();
            if (!mine.isEmpty()) {
                List<GdMatch> hist = matchMapper.selectBatchIds(mine).stream().filter(x -> x.getStatus() != MatchBizService.CANCELED).toList();
                hist.forEach(x -> hourPref.merge(x.getStartTime().getHour(), 1L, Long::sum));
                long we = hist.stream().filter(x -> x.getStartTime().getDayOfWeek().getValue() >= 6).count();
                weekendFan = hist.size() >= 3 && we * 2 > hist.size();
            }
            socialService.followingIds(memberId).forEach(id -> pals.put(id, 0L));
            mmMapper.partners(memberId, 100).forEach(x -> pals.merge(SocialService.num(x.get("memberId")), SocialService.num(x.get("games")), Long::sum));
        }
        Map<Long, GdBase> bs = bases(cand);
        List<GdMatch> out = new ArrayList<>();
        for (GdMatch m : cand) {
            List<Long> ps = players.getOrDefault(m.getId(), List.of());
            if (memberId != null && (ps.contains(memberId) || memberId.equals(m.getCreatorId()))) continue;
            if (m.getLevelLimit() != null && me != null && myRank < m.getLevelLimit()) continue;
            int score = 0;
            List<String> why = new ArrayList<>();
            Double d = distance(bs.get(m.getBaseId()), lng, lat);
            m.setDistance(d);
            if (d != null) {
                score += (int) Math.max(0, 30 - d * 3);
                if (d <= 3) why.add(d < 0.5 ? "离你很近" : "距你 " + d + "km");
            }
            int h = m.getStartTime().getHour();
            boolean weekend = m.getStartTime().getDayOfWeek() == DayOfWeek.SATURDAY || m.getStartTime().getDayOfWeek() == DayOfWeek.SUNDAY;
            if (!hourPref.isEmpty()) {
                long hit = hourPref.getOrDefault(h, 0L) * 2 + hourPref.getOrDefault(h - 1, 0L) + hourPref.getOrDefault(h + 1, 0L);
                if (hit >= 2) { score += 20; why.add("你常约的时段"); }
                if (weekendFan && weekend) score += 5;
            } else if (h >= 18 || weekend) score += 8;
            if (me != null && !ps.isEmpty()) {
                double avg = ps.stream().map(mem::get).filter(Objects::nonNull).mapToInt(x -> x.getRankLevel() == null ? 1 : x.getRankLevel()).average().orElse(myRank);
                double diff = Math.abs(avg - myRank);
                score += (int) Math.max(0, 15 - diff * 5);
                if (diff <= 1) why.add("段位相近");
            }
            List<String> palNames = ps.stream().filter(pals::containsKey).map(mem::get).filter(Objects::nonNull).map(GdMember::getNickname).toList();
            if (!palNames.isEmpty()) {
                score += Math.min(30, palNames.size() * 15);
                why.add(0, "牌友 " + palNames.get(0) + (palNames.size() > 1 ? " 等 " + palNames.size() + " 人" : "") + " 已报名");
            }
            int left = m.getMaxPlayers() - m.getJoinedCount();
            if (left == 1) { score += 12; why.add("差 1 人成局"); } else if (left == 2) score += 6;
            long hrs = Duration.between(LocalDateTime.now(), m.getStartTime()).toHours();
            if (hrs < 24) { score += 5; if (why.size() < 3) why.add(hrs < 3 ? "即将开局" : "今天就能打"); }
            if (why.isEmpty()) why.add(weekend ? "周末局" : h >= 18 ? "晚间局" : "空位充足");
            m.setRecommendScore(score);
            m.setReasons(why.stream().limit(3).toList());
            out.add(m);
        }
        out.sort(Comparator.comparing(GdMatch::getRecommendScore).reversed().thenComparing(GdMatch::getStartTime));
        List<GdMatch> r = new ArrayList<>(out.subList(0, Math.min(limit, out.size())));
        fill(r);
        return r;
    }

    private void fill(List<GdMatch> list) {
        nameHelper.bases(list, GdMatch::getBaseId, GdMatch::setBaseName);
        nameHelper.members(list, GdMatch::getCreatorId, (m, n) -> m.setCreatorName(n == null ? "平台官方" : n));
    }
}
