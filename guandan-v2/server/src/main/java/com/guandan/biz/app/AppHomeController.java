package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 首页、基地、排行榜（游客可浏览） */
@Anonymous
@RestController
@RequestMapping("/api/app")
@RequiredArgsConstructor
public class AppHomeController {
    private final GdBannerService bannerService;
    private final GdBaseService baseService;
    private final GdMemberService memberService;
    private final GdEventService eventService;
    private final GdCourseService courseService;
    private final GdMatchService matchService;
    private final ConfigService configService;
    private final NameHelper nameHelper;
    private final RecommendService recommendService;
    private final PrivacyService privacyService;

    @GetMapping("/home")
    public R<Map<String, Object>> home(@RequestParam(required = false) String city,
                                       @RequestParam(required = false) BigDecimal lng,
                                       @RequestParam(required = false) BigDecimal lat) {
        Map<String, Object> r = new LinkedHashMap<>();
        String defaultCity = configService.get("gd.app.defaultCity", "重庆市");
        String activeCity = (city != null && !city.isBlank()) ? city.trim() : defaultCity;

        // 全部营业中基地用于提取城市列表（默认城市置顶）
        List<GdBase> allActive = baseService.list(new LambdaQueryWrapper<GdBase>()
                .eq(GdBase::getStatus, 0).orderByAsc(GdBase::getSort, GdBase::getId));
        LinkedHashSet<String> citySet = new LinkedHashSet<>();
        citySet.add(defaultCity);
        for (GdBase b : allActive) {
            if (b.getCity() != null && !b.getCity().isBlank()) citySet.add(b.getCity());
        }
        distance(allActive, lng, lat);

        List<GdBase> cityBases = allActive.stream()
                .filter(b -> "全部".equals(activeCity) || activeCity.equals(b.getCity()))
                .toList();
        List<GdBase> displayBases = cityBases.isEmpty() ? allActive : cityBases;
        if (lng != null && lat != null) {
            displayBases = displayBases.stream()
                    .sorted(Comparator.comparing(GdBase::getDistance, Comparator.nullsLast(Double::compareTo))
                            .thenComparing(GdBase::getSort, Comparator.nullsLast(Integer::compareTo)))
                    .toList();
        }
        GdBase nearestBase = displayBases.isEmpty() ? null : displayBases.get(0);

        r.put("defaultCity", defaultCity);
        r.put("activeCity", activeCity);
        r.put("cities", new ArrayList<>(citySet));
        r.put("nearestBase", nearestBase);
        r.put("rankStandard", configService.get("gd.rank.standard", "GB-GP-18"));
        r.put("banners", bannerService.list(new LambdaQueryWrapper<GdBanner>().eq(GdBanner::getStatus, 0).orderByAsc(GdBanner::getSort).last("limit 6")));
        r.put("bases", displayBases.stream().limit(10).toList());
        List<GdEvent> events = eventService.list(new LambdaQueryWrapper<GdEvent>().in(GdEvent::getStatus, 0, 1).orderByAsc(GdEvent::getStartTime).last("limit 4"));
        nameHelper.bases(events, GdEvent::getBaseId, GdEvent::setBaseName);
        r.put("events", events);
        r.put("nearby", recommendService.nearby(lng, lat, 6));
        r.put("recruiting", matchService.count(new LambdaQueryWrapper<GdMatch>().eq(GdMatch::getStatus, 0)));
        r.put("notice", configService.get("gd.compliance.notice", "绿色智力竞技 · 严禁赌博 · 掼豆仅作不可提现内部积分"));
        r.put("boundary", configService.get("gd.compliance.boundary", ""));
        return R.ok(r);
    }

    @GetMapping("/bases")
    public R<PageResult<GdBase>> bases(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                       @RequestParam(required = false) String keyword, @RequestParam(required = false) String city,
                                       @RequestParam(required = false) BigDecimal lng, @RequestParam(required = false) BigDecimal lat) {
        LambdaQueryWrapper<GdBase> qw = new LambdaQueryWrapper<GdBase>().eq(GdBase::getStatus, 0)
                .and(keyword != null && !keyword.isBlank(), w -> w.like(GdBase::getName, keyword).or().like(GdBase::getAddress, keyword))
                .eq(city != null && !city.isBlank(), GdBase::getCity, city)
                .orderByDesc(GdBase::getRecommend).orderByAsc(GdBase::getSort).orderByDesc(GdBase::getId);
        Page<GdBase> p = baseService.page(new Page<>(pageNum, Math.min(pageSize, 50)), qw);
        distance(p.getRecords(), lng, lat);
        return R.ok(PageResult.of(p));
    }

    @GetMapping("/bases/{id}")
    public R<GdBase> base(@PathVariable Long id) {
        GdBase b = baseService.getById(id);
        if (b == null || b.getStatus() != 0) throw new BizException("基地不存在或已停业");
        return R.ok(b);
    }

    /** 排行榜：type=points 积分榜 / rank 段位榜（遵循个人隐私开关） */
    @GetMapping("/ranking")
    public R<Map<String, Object>> ranking(@RequestParam(defaultValue = "points") String type) {
        LambdaQueryWrapper<GdMember> qw = new LambdaQueryWrapper<GdMember>()
                .select(GdMember::getId, GdMember::getNickname, GdMember::getAvatar, GdMember::getRankLevel,
                        GdMember::getPoints, GdMember::getMatchCount, GdMember::getCity, GdMember::getPrivacyFlags)
                .eq(GdMember::getStatus, 0);
        if ("rank".equals(type)) qw.orderByDesc(GdMember::getRankLevel).orderByDesc(GdMember::getPoints);
        else qw.orderByDesc(GdMember::getPoints).orderByDesc(GdMember::getRankLevel);
        qw.orderByAsc(GdMember::getId).last("limit 100");
        List<GdMember> list = memberService.list(qw);
        LoginUser u = SecurityUtils.get();
        Long viewerId = (u != null && LoginUser.TYPE_APP.equals(u.getUserType())) ? u.getUserId() : null;
        list.forEach(m -> { privacyService.mask(m, viewerId); m.setPrivacyFlags(null); });
        Map<String, Object> r = new HashMap<>();
        r.put("list", list);
        if (viewerId != null) {
            int idx = -1;
            for (int i = 0; i < list.size(); i++) if (list.get(i).getId().equals(viewerId)) { idx = i; break; }
            r.put("myRank", idx + 1);
            r.put("me", memberService.getById(viewerId));
        }
        return R.ok(r);
    }

    @GetMapping("/banners/{id}")
    public R<GdBanner> banner(@PathVariable Long id) { return R.ok(bannerService.getById(id)); }

    private void distance(List<GdBase> list, BigDecimal lng, BigDecimal lat) {
        if (lng == null || lat == null) return;
        for (GdBase b : list) {
            if (b.getLongitude() == null || b.getLatitude() == null) continue;
            double r = 6371.0;
            double dLat = Math.toRadians(b.getLatitude().doubleValue() - lat.doubleValue());
            double dLng = Math.toRadians(b.getLongitude().doubleValue() - lng.doubleValue());
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat.doubleValue()))
                    * Math.cos(Math.toRadians(b.getLatitude().doubleValue())) * Math.sin(dLng / 2) * Math.sin(dLng / 2);
            b.setDistance(Math.round(r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10) / 10.0);
        }
    }
}
