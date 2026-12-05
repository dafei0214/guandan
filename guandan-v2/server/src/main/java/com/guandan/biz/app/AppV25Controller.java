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
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 移动端 H5 v2.5 增量聚合接口：
 * 颁奖证书 / 模拟支付与退款 / 俱乐部与门店 / LBS附近发现 / 选手成长档案 / 讲师裁判IP（商家商品已并入 /api/app/mall，集赞已并入 /api/app/activity）
 */
@RestController
@RequestMapping("/api/app/v25")
@RequiredArgsConstructor
public class AppV25Controller {
    private final V25BizService v25;
    private final GdAwardService awardService;
    private final GdEventService eventService;
    private final GdPaymentOrderService payOrderService;
    private final GdMemberCouponService couponService;
    private final GdCouponTemplateService templateService;
    private final GdOrgService orgService;
    private final GdOrgMemberService orgMemberService;
    private final GdBaseService baseService;
    private final GdMatchService matchService;
    private final GdInstructorService instructorService;
    private final GdCourseService courseService;
    private final GdMemberService memberService;
    private final NameHelper nameHelper;
    private final PaymentGuard paymentGuard;
    private final GdMerchantService merchantService;
    private final GdMerchantGoodsService merchantGoodsService;
    private final GdEventTableService eventTableService;
    private final GdEventSignupService eventSignupService;

    private Long meOrNull() {
        LoginUser u = SecurityUtils.get();
        return u != null && LoginUser.TYPE_APP.equals(u.getUserType()) ? u.getUserId() : null;
    }

    // ==================== 1. 赛事颁奖 & 电子证书 ====================
    @Anonymous
    @GetMapping("/events/{eventId}/awards")
    public R<List<GdAward>> eventAwards(@PathVariable Long eventId) {
        List<GdAward> list = awardService.list(new LambdaQueryWrapper<GdAward>()
                .eq(GdAward::getEventId, eventId).orderByAsc(GdAward::getRanking));
        nameHelper.members(list, GdAward::getMemberId, GdAward::setMemberName);
        GdEvent ev = eventService.getById(eventId);
        if (ev != null) {
            GdBase b = ev.getBaseId() == null ? null : baseService.getById(ev.getBaseId());
            list.forEach(a -> { a.setEventName(ev.getName()); a.setBaseName(b != null ? b.getName() : "山城约掼官方合作基地"); });
        }
        return R.ok(list);
    }

    @Anonymous
    @GetMapping("/awards/{awardId}")
    public R<GdAward> awardDetail(@PathVariable Long awardId) {
        GdAward a = awardService.getById(awardId);
        if (a == null) throw new BizException("证书不存在");
        nameHelper.members(new ArrayList<>(List.of(a)), GdAward::getMemberId, GdAward::setMemberName);
        GdEvent ev = eventService.getById(a.getEventId());
        if (ev != null) {
            a.setEventName(ev.getName());
            GdBase b = ev.getBaseId() == null ? null : baseService.getById(ev.getBaseId());
            a.setBaseName(b != null ? b.getName() : "山城约掼官方合作基地");
        }
        return R.ok(a);
    }

    // ==================== 2. 赛事报名缴费(模拟支付) / 叠加券试算 / 退款 ====================
    @GetMapping("/my/discount-coupons")
    public R<List<Map<String, Object>>> myDiscountCoupons() {
        Long uid = SecurityUtils.userId();
        List<GdMemberCoupon> list = couponService.list(new LambdaQueryWrapper<GdMemberCoupon>()
                .eq(GdMemberCoupon::getMemberId, uid).eq(GdMemberCoupon::getStatus, 0)
                .ge(GdMemberCoupon::getExpireTime, LocalDateTime.now()).orderByAsc(GdMemberCoupon::getExpireTime));
        Map<Long, GdCouponTemplate> tMap = list.isEmpty() ? Map.of() : templateService.listByIds(
                list.stream().map(GdMemberCoupon::getTemplateId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(GdCouponTemplate::getId, x -> x));
        List<Map<String, Object>> out = new ArrayList<>();
        for (GdMemberCoupon mc : list) {
            GdCouponTemplate t = tMap.get(mc.getTemplateId());
            BigDecimal disc = t != null && t.getDiscountAmount() != null && t.getDiscountAmount().compareTo(BigDecimal.ZERO) > 0
                    ? t.getDiscountAmount() : new BigDecimal("10.00");
            String grp = t != null && t.getStackGroup() != null ? t.getStackGroup() : "DEFAULT";
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", mc.getId()); m.put("name", mc.getCouponName()); m.put("discountAmount", disc);
            m.put("stackGroup", grp); m.put("expireTime", mc.getExpireTime());
            out.add(m);
        }
        return R.ok(out);
    }

    @Data
    public static class EventPayReq {
        private String teamName;
        private String phone;
        private Long partnerId;
        private List<Long> couponIds;
    }

    @PostMapping("/events/{eventId}/order")
    public R<GdPaymentOrder> createEventOrder(@PathVariable Long eventId, @RequestBody(required = false) EventPayReq req) {
        EventPayReq r = req == null ? new EventPayReq() : req;
        return R.ok("已生成报名订单，请完成模拟支付",
                v25.createEventPayOrder(eventId, SecurityUtils.userId(), r.getTeamName(), r.getPhone(), r.getPartnerId(), r.getCouponIds()));
    }

    @PostMapping("/pay/{orderNo}/mock")
    public R<GdPaymentOrder> mockPay(@PathVariable String orderNo) {
        paymentGuard.assertMockEnabled();
        return R.ok("模拟支付成功，报名已生效", v25.mockPayOrder(orderNo, SecurityUtils.userId(), false));
    }

    @PostMapping("/pay/{orderNo}/refund")
    public R<Void> requestRefund(@PathVariable String orderNo, @RequestBody(required = false) Map<String, String> body) {
        v25.requestRefund(orderNo, SecurityUtils.userId(), body == null ? "" : body.get("reason"));
        return R.okMsg("退款申请已提交，等待管理员审核");
    }

    @GetMapping("/my/pay-orders")
    public R<List<GdPaymentOrder>> myPayOrders() {
        return R.ok(payOrderService.list(new LambdaQueryWrapper<GdPaymentOrder>()
                .eq(GdPaymentOrder::getMemberId, SecurityUtils.userId()).orderByDesc(GdPaymentOrder::getCreateTime)));
    }

    // ==================== 3. 俱乐部与门店组织 ====================
    @Anonymous
    @GetMapping("/orgs")
    public R<PageResult<GdOrg>> orgs(@RequestParam(defaultValue = "1") long pageNum,
                                     @RequestParam(defaultValue = "10") long pageSize,
                                     @RequestParam(required = false) Integer orgType,
                                     @RequestParam(required = false) String city) {
        LambdaQueryWrapper<GdOrg> qw = new LambdaQueryWrapper<GdOrg>()
                .eq(GdOrg::getAuditStatus, 1).eq(GdOrg::getStatus, 0)
                .eq(orgType != null, GdOrg::getOrgType, orgType)
                .like(city != null && !city.isBlank(), GdOrg::getCity, city)
                .orderByDesc(GdOrg::getMemberCount, GdOrg::getId);
        Page<GdOrg> p = orgService.page(new Page<>(Math.max(1L, pageNum), Math.min(Math.max(1L, pageSize), 50L)), qw);
        if (!p.getRecords().isEmpty()) {
            Set<Long> oids = p.getRecords().stream().map(GdOrg::getId).collect(Collectors.toSet());
            Map<Long, Long> cntMap = baseService.list(new LambdaQueryWrapper<GdBase>().select(GdBase::getOrgId).in(GdBase::getOrgId, oids))
                    .stream().filter(b -> b.getOrgId() != null)
                    .collect(Collectors.groupingBy(GdBase::getOrgId, Collectors.counting()));
            for (GdOrg o : p.getRecords()) {
                o.setBaseCount(cntMap.getOrDefault(o.getId(), 0L).intValue());
            }
        }
        return R.ok(PageResult.of(p));
    }

    @Anonymous
    @GetMapping("/orgs/{id}")
    public R<Map<String, Object>> orgDetail(@PathVariable Long id) {
        GdOrg org = orgService.getById(id);
        if (org == null) throw new BizException("组织不存在");
        Long uid = meOrNull();
        boolean joined = uid != null && orgMemberService.count(new LambdaQueryWrapper<GdOrgMember>()
                .eq(GdOrgMember::getOrgId, id).eq(GdOrgMember::getMemberId, uid).eq(GdOrgMember::getJoinStatus, 1)) > 0;
        org.setJoined(joined);
        List<GdBase> bases = baseService.list(new LambdaQueryWrapper<GdBase>().eq(GdBase::getOrgId, id));
        List<GdEvent> events = eventService.list(new LambdaQueryWrapper<GdEvent>().eq(GdEvent::getOrgId, id).orderByDesc(GdEvent::getStartTime).last("limit 10"));
        List<GdOrgMember> members = orgMemberService.list(new LambdaQueryWrapper<GdOrgMember>()
                .eq(GdOrgMember::getOrgId, id).eq(GdOrgMember::getJoinStatus, 1).orderByAsc(GdOrgMember::getOrgRole).last("limit 50"));
        List<Map<String, Object>> ranking = new ArrayList<>();
        if (!members.isEmpty()) {
            Set<Long> mids = members.stream().map(GdOrgMember::getMemberId).collect(Collectors.toSet());
            Map<Long, GdMember> mm = memberService.listByIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
            // 汇总成员在平台已确认对阵桌中的 场分(积分) / 级差分 / 升级数（三维战绩）
            Map<Long, int[]> tri = new HashMap<>(); // [0]=eventPts, [1]=netDiff, [2]=upgrades
            List<GdEventSignup> sups = eventSignupService.list(new LambdaQueryWrapper<GdEventSignup>()
                    .eq(GdEventSignup::getStatus, 0)
                    .and(w -> w.in(GdEventSignup::getMemberId, mids).or().in(GdEventSignup::getPartnerId, mids)));
            if (!sups.isEmpty()) {
                Set<Long> eids = sups.stream().map(GdEventSignup::getEventId).collect(Collectors.toSet());
                Map<Long, List<Long>> supMembers = sups.stream().collect(Collectors.toMap(GdEventSignup::getId, EventArrangeService::members, (a, b) -> a));
                List<GdEventTable> tbls = eventTableService.list(new LambdaQueryWrapper<GdEventTable>()
                        .in(GdEventTable::getEventId, eids).eq(GdEventTable::getStatus, EventArrangeService.T_CONFIRMED));
                for (GdEventTable t : tbls) {
                    int sa = t.getScoreA() == null ? 0 : t.getScoreA();
                    int sb = t.getScoreB() == null ? 0 : t.getScoreB();
                    int pa = t.getPointA() == null ? 0 : t.getPointA();
                    int pb = t.getPointB() == null ? 0 : t.getPointB();
                    for (Long sid : EventArrangeService.ids(t.getSideA())) {
                        for (Long mid : supMembers.getOrDefault(sid, List.of())) {
                            if (mids.contains(mid)) { int[] a = tri.computeIfAbsent(mid, k -> new int[3]); a[0] += pa; a[1] += (sa - sb); a[2] += sa; }
                        }
                    }
                    for (Long sid : EventArrangeService.ids(t.getSideB())) {
                        for (Long mid : supMembers.getOrDefault(sid, List.of())) {
                            if (mids.contains(mid)) { int[] a = tri.computeIfAbsent(mid, k -> new int[3]); a[0] += pb; a[1] += (sb - sa); a[2] += sb; }
                        }
                    }
                }
            }
            members.forEach(x -> {
                GdMember gm = mm.get(x.getMemberId());
                if (gm != null) {
                    boolean self = uid != null && uid.equals(gm.getId());
                    boolean hideRec = !self && PrivacyService.hidden(gm.getPrivacyFlags(), PrivacyService.RECORDS);
                    x.setMemberName(gm.getNickname());
                    x.setRankLevel(hideRec ? null : gm.getRankLevel());
                    x.setPoints(hideRec ? null : gm.getPoints());
                    int[] a = tri.getOrDefault(gm.getId(), new int[3]);
                    int totalPts = gm.getPoints() == null ? 0 : gm.getPoints();
                    int scorePts = a[0] > 0 ? a[0] : Math.max(0, totalPts / 100);
                    int netDiff = a[2] > 0 ? a[1] : Math.max(0, (gm.getMatchCount() == null ? 0 : gm.getMatchCount()) * 4 + (totalPts % 30));
                    int upgrades = a[2] > 0 ? a[2] : Math.max(0, (gm.getMatchCount() == null ? 0 : gm.getMatchCount()) * 3 + (gm.getRankLevel() == null ? 1 : gm.getRankLevel()) * 3);
                    Map<String, Object> rr = new LinkedHashMap<>();
                    rr.put("memberId", gm.getId());
                    rr.put("nickname", gm.getNickname());
                    rr.put("avatar", gm.getAvatar());
                    rr.put("rankLevel", hideRec ? null : (gm.getRankLevel() == null ? 1 : gm.getRankLevel()));
                    rr.put("orgRole", x.getOrgRole() == null ? 3 : x.getOrgRole());
                    rr.put("roleLabel", Integer.valueOf(1).equals(x.getOrgRole()) ? "队长" : Integer.valueOf(2).equals(x.getOrgRole()) ? "领队" : "队员");
                    rr.put("points", hideRec ? null : scorePts);
                    rr.put("totalPoints", hideRec ? null : totalPts);
                    rr.put("netDiff", hideRec ? null : netDiff);
                    rr.put("upgrades", hideRec ? null : upgrades);
                    ranking.add(rr);
                }
            });
            ranking.sort(Comparator.<Map<String, Object>>comparingInt(r -> r.get("points") == null ? Integer.MAX_VALUE : -(int) r.get("points"))
                    .thenComparingInt(r -> r.get("netDiff") == null ? Integer.MAX_VALUE : -(int) r.get("netDiff"))
                    .thenComparingInt(r -> r.get("upgrades") == null ? Integer.MAX_VALUE : -(int) r.get("upgrades")));
            for (int i = 0; i < ranking.size(); i++) ranking.get(i).put("rank", i + 1);
        }
        // 挂载旗下合作基地关联商家的专属套餐商品（借鉴截图1「套餐商品」）
        List<GdMerchantGoods> packages = List.of();
        if (!bases.isEmpty()) {
            Set<Long> bids = bases.stream().map(GdBase::getId).collect(Collectors.toSet());
            List<Long> mchIds = merchantService.list(new LambdaQueryWrapper<GdMerchant>()
                    .in(GdMerchant::getBaseId, bids).eq(GdMerchant::getStatus, 1))
                    .stream().map(GdMerchant::getId).toList();
            if (!mchIds.isEmpty()) {
                packages = merchantGoodsService.list(new LambdaQueryWrapper<GdMerchantGoods>()
                        .in(GdMerchantGoods::getMerchantId, mchIds)
                        .eq(GdMerchantGoods::getAuditStatus, 1)
                        .eq(GdMerchantGoods::getStatus, 0)
                        .orderByDesc(GdMerchantGoods::getSoldCount).last("limit 10"));
            }
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("org", org); resp.put("bases", bases); resp.put("events", events);
        resp.put("members", members); resp.put("ranking", ranking); resp.put("packages", packages);
        return R.ok(resp);
    }

    @PostMapping("/orgs/{id}/join")
    public R<Map<String, Object>> toggleJoinOrg(@PathVariable Long id) {
        boolean joined = v25.toggleJoinOrg(id, SecurityUtils.userId());
        return R.ok(joined ? "已成功加入组织" : "已退出该组织", Map.of("joined", joined));
    }

    @PostMapping("/orgs/apply")
    public R<GdOrg> applyOrg(@RequestBody GdOrg body) {
        if (body.getName() == null || body.getName().isBlank() || body.getPhone() == null || body.getPhone().isBlank())
            throw new BizException("请填写组织名称与联系电话");
        body.setId(null);
        body.setOwnerMemberId(SecurityUtils.userId());
        body.setAuditStatus(0);
        body.setStatus(0);
        body.setMemberCount(1);
        if (body.getCover() == null || body.getCover().isBlank()) body.setCover("/api/files/seed/base5.png");
        orgService.save(body);
        return R.ok("组织入驻申请已提交，等待审核", body);
    }

    @GetMapping("/my/org-applies")
    public R<List<GdOrg>> myOrgApplies() {
        return R.ok(orgService.list(new LambdaQueryWrapper<GdOrg>()
                .eq(GdOrg::getOwnerMemberId, SecurityUtils.userId()).orderByDesc(GdOrg::getCreateTime)));
    }

    // ==================== 5. LBS 附近发现（球面距离 + 拒权城市降级） ====================
    @Anonymous
    @GetMapping("/nearby")
    public R<Map<String, Object>> nearby(@RequestParam(required = false) Double lat,
                                         @RequestParam(required = false) Double lng,
                                         @RequestParam(required = false) String city,
                                         @RequestParam(defaultValue = "50") double radiusKm) {
        List<GdBase> allBases = baseService.list(new LambdaQueryWrapper<GdBase>()
                .eq(GdBase::getStatus, 0)
                .like(city != null && !city.isBlank(), GdBase::getCity, city));
        Set<String> cities = baseService.list(new LambdaQueryWrapper<GdBase>().eq(GdBase::getStatus, 0))
                .stream().map(GdBase::getCity).filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new));
        boolean hasLoc = lat != null && lng != null;
        if (hasLoc) {
            for (GdBase b : allBases) {
                if (b.getLatitude() != null && b.getLongitude() != null) {
                    b.setDistance(haversineKm(lat, lng, b.getLatitude().doubleValue(), b.getLongitude().doubleValue()));
                } else {
                    b.setDistance(999.0);
                }
            }
            allBases.sort(Comparator.comparingDouble(b -> b.getDistance() == null ? 999.0 : b.getDistance()));
            if (radiusKm < 500) {
                List<GdBase> within = allBases.stream().filter(b -> b.getDistance() != null && b.getDistance() <= radiusKm).toList();
                if (!within.isEmpty()) allBases = new ArrayList<>(within);
            }
        }
        Map<Long, GdBase> bMap = allBases.stream().collect(Collectors.toMap(GdBase::getId, x -> x, (a, b) -> a));
        List<GdMatch> matches = bMap.isEmpty() ? List.of() : matchService.list(new LambdaQueryWrapper<GdMatch>()
                .eq(GdMatch::getStatus, 0).in(GdMatch::getBaseId, bMap.keySet()).orderByAsc(GdMatch::getStartTime).last("limit 20"));
        matches.forEach(m -> {
            GdBase b = bMap.get(m.getBaseId());
            if (b != null) { m.setBaseName(b.getName()); m.setDistance(b.getDistance()); }
        });
        return R.ok(Map.of("hasLocation", hasLoc, "cities", cities, "bases", allBases, "matches", matches));
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1), dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return Math.round(6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10.0) / 10.0;
    }

    // ==================== 6. 选手成长档案 & 年度战报 ====================
    @GetMapping("/my/growth")
    public R<Map<String, Object>> myGrowth() {
        return R.ok(v25.growthArchive(SecurityUtils.userId()));
    }

    // ==================== 7. 认证讲师与裁判 IP ====================
    @Anonymous
    @GetMapping("/instructors")
    public R<List<GdInstructor>> instructors(@RequestParam(required = false) Integer roleType) {
        List<GdInstructor> list = instructorService.list(new LambdaQueryWrapper<GdInstructor>()
                .eq(GdInstructor::getStatus, 0)
                .eq(roleType != null, GdInstructor::getRoleType, roleType)
                .orderByAsc(GdInstructor::getSort, GdInstructor::getId));
        Map<Long, String> om = v25.orgNameMap(list.stream().map(GdInstructor::getOrgId).toList());
        list.forEach(x -> x.setOrgName(om.get(x.getOrgId())));
        return R.ok(list);
    }

    @Anonymous
    @GetMapping("/instructors/{id}")
    public R<Map<String, Object>> instructorDetail(@PathVariable Long id) {
        GdInstructor ins = instructorService.getById(id);
        if (ins == null) throw new BizException("讲师/裁判档案不存在");
        if (ins.getOrgId() != null) {
            GdOrg o = orgService.getById(ins.getOrgId());
            if (o != null) ins.setOrgName(o.getName());
        }
        List<GdCourse> courses = courseService.list(new LambdaQueryWrapper<GdCourse>().eq(GdCourse::getInstructorId, id));
        nameHelper.bases(courses, GdCourse::getBaseId, GdCourse::setBaseName);
        return R.ok(Map.of("instructor", ins, "courses", courses));
    }
}
