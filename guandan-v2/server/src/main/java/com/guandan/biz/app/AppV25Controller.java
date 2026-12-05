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
 * 颁奖证书 / 模拟支付与退款 / 俱乐部与门店 / 商家引流套餐与核销 / LBS附近发现 / 选手成长档案 / 讲师裁判IP / 集赞解锁券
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
    private final GdMerchantItemService itemService;
    private final GdMerchantOrderService merchantOrderService;
    private final GdInstructorService instructorService;
    private final GdCourseService courseService;
    private final GdMemberService memberService;
    private final GdCouponLikeService likeService;
    private final NameHelper nameHelper;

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
            list.forEach(a -> { a.setEventName(ev.getName()); a.setBaseName(b != null ? b.getName() : "智弈官方合作基地"); });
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
            a.setBaseName(b != null ? b.getName() : "智弈官方合作基地");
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
        Page<GdOrg> p = orgService.page(new Page<>(pageNum, pageSize), qw);
        for (GdOrg o : p.getRecords()) {
            o.setBaseCount((int) baseService.count(new LambdaQueryWrapper<GdBase>().eq(GdBase::getOrgId, o.getId())));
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
                .eq(GdOrgMember::getOrgId, id).eq(GdOrgMember::getJoinStatus, 1).orderByAsc(GdOrgMember::getOrgRole).last("limit 20"));
        if (!members.isEmpty()) {
            Map<Long, GdMember> mm = memberService.listByIds(members.stream().map(GdOrgMember::getMemberId).collect(Collectors.toSet()))
                    .stream().collect(Collectors.toMap(GdMember::getId, x -> x));
            members.forEach(x -> {
                GdMember gm = mm.get(x.getMemberId());
                if (gm != null) { x.setMemberName(gm.getNickname()); x.setRankLevel(gm.getRankLevel()); x.setPoints(gm.getPoints()); }
            });
        }
        return R.ok(Map.of("org", org, "bases", bases, "events", events, "members", members));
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

    // ==================== 4. 商家引流商品与核销 ====================
    @Anonymous
    @GetMapping("/merchant/items")
    public R<List<GdMerchantItem>> merchantItems(@RequestParam(required = false) Long baseId) {
        List<GdMerchantItem> list = itemService.list(new LambdaQueryWrapper<GdMerchantItem>()
                .eq(GdMerchantItem::getStatus, 0)
                .eq(baseId != null, GdMerchantItem::getBaseId, baseId)
                .orderByAsc(GdMerchantItem::getSort).orderByDesc(GdMerchantItem::getSoldCount));
        nameHelper.bases(list, GdMerchantItem::getBaseId, GdMerchantItem::setBaseName);
        return R.ok(list);
    }

    @PostMapping("/merchant/orders")
    public R<GdMerchantOrder> buyItem(@RequestBody Map<String, Object> body) {
        Long itemId = Long.valueOf(String.valueOf(body.get("itemId")));
        int qty = body.get("quantity") == null ? 1 : Integer.parseInt(String.valueOf(body.get("quantity")));
        String remark = body.get("remark") == null ? null : String.valueOf(body.get("remark"));
        return R.ok("下单成功（模拟支付），已生成到店核销码", v25.buyMerchantItem(itemId, qty, SecurityUtils.userId(), remark));
    }

    @GetMapping("/my/merchant-orders")
    public R<List<GdMerchantOrder>> myMerchantOrders() {
        List<GdMerchantOrder> list = merchantOrderService.list(new LambdaQueryWrapper<GdMerchantOrder>()
                .eq(GdMerchantOrder::getMemberId, SecurityUtils.userId()).orderByDesc(GdMerchantOrder::getCreateTime));
        nameHelper.bases(list, GdMerchantOrder::getBaseId, GdMerchantOrder::setBaseName);
        return R.ok(list);
    }

    @PostMapping("/merchant/orders/{id}/refund")
    public R<Void> refundMerchant(@PathVariable Long id) {
        v25.refundMerchantOrder(id, SecurityUtils.userId(), "会员自助申请退款");
        return R.okMsg("已模拟原路退款");
    }

    @PostMapping("/owner/merchant-verify")
    public R<GdMerchantOrder> ownerVerifyMerchant(@RequestBody Map<String, String> body) {
        Long uid = SecurityUtils.userId();
        List<GdBase> myBases = baseService.list(new LambdaQueryWrapper<GdBase>().eq(GdBase::getOwnerId, uid));
        if (myBases.isEmpty()) throw new BizException(403, "您不是合作基地负责人，无核销权限");
        String code = body.get("verifyCode");
        GdMerchantOrder target = merchantOrderService.getOne(new LambdaQueryWrapper<GdMerchantOrder>().eq(GdMerchantOrder::getVerifyCode, code == null ? "" : code.trim().toUpperCase()));
        if (target == null) throw new BizException("核销码不存在");
        boolean owns = myBases.stream().anyMatch(b -> b.getId().equals(target.getBaseId()));
        if (!owns) throw new BizException(403, "该订单不属于您负责的基地");
        GdMember me = memberService.getById(uid);
        return R.ok("商家套餐核销成功", v25.verifyMerchantOrder(code, target.getId(), target.getBaseId(), me != null ? me.getNickname() : "基地老板"));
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

    // ==================== 8. 集赞解锁优惠券 ====================
    @Anonymous
    @GetMapping("/likes/templates")
    public R<List<GdCouponTemplate>> likeTemplates() {
        return R.ok(templateService.list(new LambdaQueryWrapper<GdCouponTemplate>()
                .eq(GdCouponTemplate::getPlayType, 1).eq(GdCouponTemplate::getStatus, 0)));
    }

    @GetMapping("/likes/my")
    public R<List<GdCouponLike>> myLikes() {
        List<GdCouponLike> list = likeService.list(new LambdaQueryWrapper<GdCouponLike>()
                .eq(GdCouponLike::getOwnerMemberId, SecurityUtils.userId()).orderByDesc(GdCouponLike::getCreateTime));
        v25.fillLike(list);
        return R.ok(list);
    }

    @PostMapping("/likes/start/{templateId}")
    public R<GdCouponLike> startLike(@PathVariable Long templateId) {
        return R.ok("已开启集赞任务，快分享助力码给牌友吧！", v25.startLikeTask(templateId, SecurityUtils.userId()));
    }

    @PostMapping("/likes/boost")
    public R<Map<String, Object>> boostLike(@RequestBody Map<String, Object> body) {
        String code = String.valueOf(body.getOrDefault("shareCode", ""));
        boolean sim = Boolean.TRUE.equals(body.get("simulate"));
        String simName = sim ? ("演示牌友" + (new Random().nextInt(90) + 10)) : null;
        return R.ok(v25.boostLikeTask(code, SecurityUtils.userId(), simName));
    }
}
