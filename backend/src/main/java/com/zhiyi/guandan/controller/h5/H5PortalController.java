package com.zhiyi.guandan.controller.h5;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.PageResult;
import com.zhiyi.guandan.common.R;
import com.zhiyi.guandan.common.UserContext;
import com.zhiyi.guandan.entity.biz.*;
import com.zhiyi.guandan.entity.sys.SysUser;
import com.zhiyi.guandan.mapper.*;
import com.zhiyi.guandan.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 移动端 H5 / 小程序用户端聚合接口（支持无限滚动上滑加载下一页，无分页器UI）
 */
@RestController
@RequestMapping("/api/h5")
@RequiredArgsConstructor
public class H5PortalController {
    private final GdBannerMapper bannerMapper;
    private final GdBaseMapper baseMapper;
    private final GdBaseApplyMapper baseApplyMapper;
    private final GdMatchMapper matchMapper;
    private final GdMatchSignupMapper matchSignupMapper;
    private final GdTournamentMapper tournamentMapper;
    private final GdCourseMapper courseMapper;
    private final GdMemberBaseQuotaMapper quotaMapper;
    private final GdCouponMapper couponMapper;
    private final GdScoreRecordMapper scoreRecordMapper;
    private final GdInviteRecordMapper inviteRecordMapper;
    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;

    private Long resolveOptionalUserId(HttpServletRequest request) {
        if (UserContext.getUserId() != null) return UserContext.getUserId();
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            try {
                Claims c = jwtUtil.parseToken(token.substring(7));
                return Long.valueOf(c.getSubject());
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    @GetMapping("/home")
    public R<Map<String, Object>> home() {
        List<GdBanner> banners = bannerMapper.selectList(
                new LambdaQueryWrapper<GdBanner>()
                        .eq(GdBanner::getStatus, 1)
                        .orderByAsc(GdBanner::getSortOrder));
        long activeMatches = matchMapper.selectCount(new LambdaQueryWrapper<GdMatch>().eq(GdMatch::getStatus, 0));
        long activeTournaments = tournamentMapper.selectCount(new LambdaQueryWrapper<GdTournament>().eq(GdTournament::getStatus, 1));
        return R.ok(Map.of(
                "banners", banners,
                "stats", Map.of("activeMatches", activeMatches, "activeTournaments", activeTournaments)
        ));
    }

    @GetMapping("/bases")
    public R<PageResult<GdBase>> listBases(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "6") int pageSize,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String keyword,
            HttpServletRequest request) {
        QueryWrapper<GdBase> qw = new QueryWrapper<GdBase>()
                .eq("status", 1)
                .orderByDesc("recommend_flag", "rating", "create_time");
        if (city != null && !city.isBlank()) qw.like("city", city);
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("base_name", keyword).or().like("address", keyword));
        }
        Page<GdBase> page = baseMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        Long uid = resolveOptionalUserId(request);
        if (uid != null && !page.getRecords().isEmpty()) {
            Map<Long, Integer> qMap = quotaMapper.selectList(
                            new LambdaQueryWrapper<GdMemberBaseQuota>().eq(GdMemberBaseQuota::getUserId, uid))
                    .stream().collect(Collectors.toMap(GdMemberBaseQuota::getBaseId, GdMemberBaseQuota::getRemainingTimes, (a, b) -> a));
            page.getRecords().forEach(b -> b.setMyRemainingTimes(qMap.getOrDefault(b.getId(), 0)));
        }
        return R.ok(PageResult.of(page));
    }

    @GetMapping("/matches")
    public R<PageResult<GdMatch>> listMatches(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "8") int pageSize,
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) String dateScope,
            @RequestParam(required = false) Boolean mineOnly,
            HttpServletRequest request) {
        Long uid = resolveOptionalUserId(request);
        QueryWrapper<GdMatch> qw = new QueryWrapper<GdMatch>().orderByAsc("status").orderByDesc("create_time");
        if (baseId != null) qw.eq("base_id", baseId);
        if ("today".equals(dateScope)) {
            qw.between("match_time", LocalDate.now().atStartOfDay(), LocalDate.now().plusDays(1).atStartOfDay());
        } else if ("tomorrow".equals(dateScope)) {
            qw.between("match_time", LocalDate.now().plusDays(1).atStartOfDay(), LocalDate.now().plusDays(2).atStartOfDay());
        } else if ("week".equals(dateScope)) {
            qw.between("match_time", LocalDate.now().atStartOfDay(), LocalDate.now().plusDays(7).atStartOfDay());
        }
        if (Boolean.TRUE.equals(mineOnly) && uid != null) {
            List<Long> myMatchIds = matchSignupMapper.selectList(
                            new LambdaQueryWrapper<GdMatchSignup>().eq(GdMatchSignup::getUserId, uid))
                    .stream().map(GdMatchSignup::getMatchId).toList();
            if (myMatchIds.isEmpty()) {
                return R.ok(PageResult.of(new Page<>(pageNum, pageSize)));
            }
            qw.in("id", myMatchIds);
        }
        Page<GdMatch> page = matchMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        if (!page.getRecords().isEmpty()) {
            List<Long> mids = page.getRecords().stream().map(GdMatch::getId).toList();
            Map<Long, List<GdMatchSignup>> grouped = matchSignupMapper.selectList(
                            new LambdaQueryWrapper<GdMatchSignup>().in(GdMatchSignup::getMatchId, mids))
                    .stream().collect(Collectors.groupingBy(GdMatchSignup::getMatchId));
            for (GdMatch m : page.getRecords()) {
                List<GdMatchSignup> ps = grouped.getOrDefault(m.getId(), List.of());
                m.setParticipants(ps);
                m.setJoined(uid != null && ps.stream().anyMatch(s -> uid.equals(s.getUserId())));
            }
        }
        return R.ok(PageResult.of(page));
    }

    @GetMapping("/tournaments")
    public R<PageResult<GdTournament>> listTournaments(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "8") int pageSize) {
        QueryWrapper<GdTournament> qw = new QueryWrapper<GdTournament>().orderByAsc("status").orderByDesc("create_time");
        return R.ok(PageResult.of(tournamentMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @GetMapping("/courses")
    public R<PageResult<GdCourse>> listCourses(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "8") int pageSize,
            @RequestParam(required = false) String category) {
        QueryWrapper<GdCourse> qw = new QueryWrapper<GdCourse>().orderByDesc("create_time");
        if (category != null && !category.isBlank()) qw.eq("category", category);
        return R.ok(PageResult.of(courseMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @GetMapping("/rankings")
    public R<PageResult<SysUser>> rankings(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "15") int pageSize,
            @RequestParam(defaultValue = "dan") String type) {
        QueryWrapper<SysUser> qw = new QueryWrapper<SysUser>().eq("status", 1);
        if ("points".equalsIgnoreCase(type)) {
            qw.orderByDesc("total_points", "dan_level");
        } else {
            qw.orderByDesc("dan_level", "total_points");
        }
        return R.ok(PageResult.of(userMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @GetMapping("/my/profile")
    public R<Map<String, Object>> myProfile() {
        Long uid = UserContext.getUserId();
        SysUser user = userMapper.selectById(uid);
        List<GdMemberBaseQuota> quotas = quotaMapper.selectList(
                new LambdaQueryWrapper<GdMemberBaseQuota>()
                        .eq(GdMemberBaseQuota::getUserId, uid)
                        .orderByDesc(GdMemberBaseQuota::getRemainingTimes));
        long unusedCoupons = couponMapper.selectCount(
                new LambdaQueryWrapper<GdCoupon>().eq(GdCoupon::getUserId, uid).eq(GdCoupon::getStatus, 0));
        long invitedCount = inviteRecordMapper.selectCount(
                new LambdaQueryWrapper<GdInviteRecord>().eq(GdInviteRecord::getInviterId, uid));
        long myMatchesCount = matchSignupMapper.selectCount(
                new LambdaQueryWrapper<GdMatchSignup>().eq(GdMatchSignup::getUserId, uid));
        int totalRemaining = quotas.stream().mapToInt(q -> q.getRemainingTimes() == null ? 0 : q.getRemainingTimes()).sum();

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("user", user);
        map.put("quotas", quotas);
        map.put("totalRemainingTimes", totalRemaining);
        map.put("unusedCoupons", unusedCoupons);
        map.put("invitedCount", invitedCount);
        map.put("myMatchesCount", myMatchesCount);
        return R.ok(map);
    }

    @GetMapping("/my/coupons")
    public R<PageResult<GdCoupon>> myCoupons(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer status) {
        QueryWrapper<GdCoupon> qw = new QueryWrapper<GdCoupon>()
                .eq("user_id", UserContext.getUserId())
                .orderByAsc("status").orderByDesc("create_time");
        if (status != null) qw.eq("status", status);
        return R.ok(PageResult.of(couponMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @GetMapping("/my/scores")
    public R<PageResult<GdScoreRecord>> myScores(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize) {
        QueryWrapper<GdScoreRecord> qw = new QueryWrapper<GdScoreRecord>()
                .eq("user_id", UserContext.getUserId())
                .orderByDesc("create_time");
        return R.ok(PageResult.of(scoreRecordMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @GetMapping("/my/base-applies")
    public R<List<GdBaseApply>> myBaseApplies() {
        return R.ok(baseApplyMapper.selectList(
                new LambdaQueryWrapper<GdBaseApply>()
                        .eq(GdBaseApply::getApplyUserId, UserContext.getUserId())
                        .orderByDesc(GdBaseApply::getCreateTime)));
    }

    @GetMapping("/my/invites")
    public R<List<GdInviteRecord>> myInvites() {
        return R.ok(inviteRecordMapper.selectList(
                new LambdaQueryWrapper<GdInviteRecord>()
                        .eq(GdInviteRecord::getInviterId, UserContext.getUserId())
                        .orderByDesc(GdInviteRecord::getCreateTime)));
    }
}
