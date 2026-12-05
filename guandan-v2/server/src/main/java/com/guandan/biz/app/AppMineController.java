package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.RedisCache;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/** 我的：个人中心、会员中心、优惠券、段位积分、消息、邀请、基地入驻 */
@RestController
@RequestMapping("/api/app/mine")
@RequiredArgsConstructor
public class AppMineController {
    public static final String VERIFY_KEY = "verify:code:";
    private static final SecureRandom RND = new SecureRandom();
    private final GdMemberService memberService;
    private final GdMemberCardService cardService;
    private final GdCardTypeService cardTypeService;
    private final GdCardOrderService orderService;
    private final GdMemberCouponService couponService;
    private final GdMessageService messageService;
    private final GdInviteRecordService inviteService;
    private final GdBaseApplyService applyService;
    private final GdBaseService baseService;
    private final GdPointLogService pointLogService;
    private final GdRankLogService rankLogService;
    private final CardBizService cardBizService;
    private final ComplianceService complianceService;
    private final ConfigService configService;
    private final NameHelper nameHelper;
    private final RedisCache redisCache;
    private final PromoBizService promoBizService;
    private final PaymentGuard paymentGuard;
    private final GdEventWorkerService eventWorkerService;
    private final GdOrgMemberService orgMemberService;
    private final GdMerchantService merchantService;
    private final ImService imService;

    @GetMapping("/info")
    public R<Map<String, Object>> info() {
        Long uid = SecurityUtils.userId();
        GdMember m = memberService.getById(uid);
        if (m == null) throw new BizException(401, "账号不存在");
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("member", m);
        r.put("cardRemain", cardService.list(new LambdaQueryWrapper<GdMemberCard>().eq(GdMemberCard::getMemberId, uid).eq(GdMemberCard::getStatus, 0)
                .gt(GdMemberCard::getExpireTime, LocalDateTime.now())).stream().mapToInt(GdMemberCard::getRemainTimes).sum());
        r.put("couponCount", couponService.count(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getMemberId, uid).eq(GdMemberCoupon::getStatus, 0)));
        r.put("unread", messageService.count(new LambdaQueryWrapper<GdMessage>().eq(GdMessage::getMemberId, uid).eq(GdMessage::getReadFlag, 0)));
        r.put("inviteCount", inviteService.count(new LambdaQueryWrapper<GdInviteRecord>().eq(GdInviteRecord::getInviterId, uid)));
        r.put("ownerBases", baseService.list(new LambdaQueryWrapper<GdBase>().eq(GdBase::getOwnerId, uid).select(GdBase::getId, GdBase::getName)));
        GdAgent ag = promoBizService.activeAgent(uid);
        r.put("agent", ag);
        r.put("inviteBannerBeans", configService.getLong("gd.promo.inviteBannerBeans", 100L));
        long refCnt = eventWorkerService.count(new LambdaQueryWrapper<GdEventWorker>().eq(GdEventWorker::getMemberId, uid));
        r.put("refereeCount", refCnt);
        r.put("orgCount", orgMemberService.count(new LambdaQueryWrapper<GdOrgMember>().eq(GdOrgMember::getMemberId, uid).eq(GdOrgMember::getJoinStatus, 1)));
        r.put("isMerchant", merchantService.count(new LambdaQueryWrapper<GdMerchant>().eq(GdMerchant::getOwnerId, uid).eq(GdMerchant::getStatus, 1)) > 0);
        r.put("imUnread", imService.totalUnread(uid));
        r.put("friendApplies", imService.pendingApplies(uid));
        return R.ok(r);
    }

    @PutMapping("/profile")
    public R<Void> profile(@RequestBody GdMember b) {
        complianceService.check(b.getNickname());
        GdMember u = new GdMember();
        u.setId(SecurityUtils.userId());
        u.setNickname(b.getNickname());
        u.setAvatar(b.getAvatar());
        u.setGender(b.getGender());
        u.setCity(b.getCity());
        u.setRealName(b.getRealName());
        if (b.getPrivacyFlags() != null) u.setPrivacyFlags(b.getPrivacyFlags() & 0x1F);
        memberService.updateById(u);
        return R.ok();
    }

    /** 查询个人隐私设置 */
    @GetMapping("/privacy")
    public R<Map<String, Object>> getPrivacy() {
        GdMember m = memberService.getById(SecurityUtils.userId());
        int f = m == null || m.getPrivacyFlags() == null ? PrivacyService.DEFAULT_FLAGS : m.getPrivacyFlags();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("privacyFlags", f);
        r.put("hidePhone", PrivacyService.hidden(f, PrivacyService.PHONE));
        r.put("hideRecords", PrivacyService.hidden(f, PrivacyService.RECORDS));
        r.put("hidePhotos", PrivacyService.hidden(f, PrivacyService.PHOTOS));
        r.put("hideBasic", PrivacyService.hidden(f, PrivacyService.BASIC));
        return R.ok(r);
    }

    /** 保存个人隐私设置（支持传位掩码 privacyFlags 或 4 个布尔开关） */
    @PutMapping("/privacy")
    public R<Map<String, Object>> savePrivacy(@RequestBody Map<String, Object> body) {
        int f;
        if (body.get("privacyFlags") instanceof Number n) {
            f = n.intValue() & 0x0F;
        } else {
            f = 0;
            if (Boolean.TRUE.equals(body.get("hidePhone"))) f |= PrivacyService.PHONE;
            if (Boolean.TRUE.equals(body.get("hideRecords"))) f |= PrivacyService.RECORDS;
            if (Boolean.TRUE.equals(body.get("hidePhotos"))) f |= PrivacyService.PHOTOS;
            if (Boolean.TRUE.equals(body.get("hideBasic"))) f |= PrivacyService.BASIC;
        }
        GdMember u = new GdMember();
        u.setId(SecurityUtils.userId());
        u.setPrivacyFlags(f);
        memberService.updateById(u);
        return getPrivacy();
    }

    /** 会员卡：按基地维度汇总剩余免费次数 */
    @GetMapping("/cards")
    public R<Map<String, Object>> cards() {
        Long uid = SecurityUtils.userId();
        List<GdMemberCard> cards = cardService.list(new LambdaQueryWrapper<GdMemberCard>().eq(GdMemberCard::getMemberId, uid).orderByAsc(GdMemberCard::getStatus).orderByDesc(GdMemberCard::getId));
        nameHelper.bases(cards, GdMemberCard::getBaseId, GdMemberCard::setBaseName);
        Map<Long, List<GdMemberCard>> byBase = cards.stream().filter(c -> c.getStatus() == 0 && c.getExpireTime().isAfter(LocalDateTime.now()))
                .collect(Collectors.groupingBy(GdMemberCard::getBaseId, LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> bases = new ArrayList<>();
        byBase.forEach((bid, l) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("baseId", bid);
            m.put("baseName", l.get(0).getBaseName());
            m.put("remainTimes", l.stream().mapToInt(GdMemberCard::getRemainTimes).sum());
            m.put("cardCount", l.size());
            m.put("nearestExpire", l.stream().map(GdMemberCard::getExpireTime).min(Comparator.naturalOrder()).orElse(null));
            bases.add(m);
        });
        Map<String, Object> r = new HashMap<>();
        r.put("bases", bases);
        r.put("cards", cards);
        // 续费提醒：剩余次数不足或即将到期的正常卡
        int remindTimes = (int) configService.getLong("gd.card.remindTimes", 2), remindDays = (int) configService.getLong("gd.card.remindDays", 7);
        List<Map<String, Object>> reminders = new ArrayList<>();
        for (GdMemberCard c : cards) {
            if (c.getStatus() != 0 || c.getExpireTime().isBefore(LocalDateTime.now())) continue;
            boolean low = c.getRemainTimes() <= remindTimes, soon = c.getExpireTime().isBefore(LocalDateTime.now().plusDays(remindDays));
            if (!low && !soon) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("cardId", c.getId()); m.put("cardName", c.getCardName()); m.put("baseId", c.getBaseId()); m.put("baseName", c.getBaseName());
            m.put("cardTypeId", c.getCardTypeId()); m.put("remainTimes", c.getRemainTimes()); m.put("expireTime", c.getExpireTime());
            m.put("reason", (low ? "仅剩 " + c.getRemainTimes() + " 次" : "") + (low && soon ? "，" : "") + (soon ? c.getExpireTime().toLocalDate() + " 到期" : ""));
            reminders.add(m);
        }
        r.put("reminders", reminders);
        return R.ok(r);
    }

    @GetMapping("/cardTypes")
    public R<List<GdCardType>> cardTypes() {
        return R.ok(cardTypeService.list(new LambdaQueryWrapper<GdCardType>().eq(GdCardType::getStatus, 0).orderByAsc(GdCardType::getSort)));
    }

    @PostMapping("/orders")
    public R<GdCardOrder> createOrder(@RequestBody GdCardOrder b) {
        return R.ok(cardBizService.createOrder(SecurityUtils.userId(), b.getCardTypeId(), b.getBaseId()));
    }

    /**
     * 支付：当前为模拟支付（gd.pay.mock=true）。正式上线时改为调用微信支付 JSAPI 下单，
     * 前端拉起支付后由 /api/app/pay/notify 回调调用 CardBizService.paySuccess。
     */
    @PostMapping("/orders/{orderNo}/pay")
    public R<GdMemberCard> pay(@PathVariable String orderNo) {
        GdCardOrder o = orderService.getOne(new LambdaQueryWrapper<GdCardOrder>().eq(GdCardOrder::getOrderNo, orderNo));
        if (o == null || !o.getMemberId().equals(SecurityUtils.userId())) throw new BizException("订单不存在");
        paymentGuard.assertMockEnabled();
        return R.ok(cardBizService.paySuccess(orderNo, 1, "MOCK" + System.currentTimeMillis()));
    }

    @GetMapping("/orders")
    public R<PageResult<GdCardOrder>> orders(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize) {
        Page<GdCardOrder> p = orderService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdCardOrder>()
                .eq(GdCardOrder::getMemberId, SecurityUtils.userId()).orderByDesc(GdCardOrder::getId));
        nameHelper.bases(p.getRecords(), GdCardOrder::getBaseId, GdCardOrder::setBaseName);
        return R.ok(PageResult.of(p));
    }

    @GetMapping("/coupons")
    public R<PageResult<GdMemberCoupon>> coupons(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                                 @RequestParam(defaultValue = "0") Integer status) {
        Page<GdMemberCoupon> p = couponService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdMemberCoupon>()
                .eq(GdMemberCoupon::getMemberId, SecurityUtils.userId()).eq(GdMemberCoupon::getStatus, status).orderByDesc(GdMemberCoupon::getId));
        nameHelper.bases(p.getRecords(), GdMemberCoupon::getBaseId, GdMemberCoupon::setBaseName);
        return R.ok(PageResult.of(p));
    }

    /** 生成核销码（6 位数字，5 分钟有效），基地老板扫码或输入后核销 */
    @PostMapping("/verifyCode")
    public R<Map<String, Object>> verifyCode() {
        Long uid = SecurityUtils.userId();
        String code;
        int tries = 0;
        do { code = String.format("%06d", RND.nextInt(1_000_000)); } while (redisCache.getStr(VERIFY_KEY + code) != null && ++tries < 10);
        redisCache.set(VERIFY_KEY + code, String.valueOf(uid), 5, TimeUnit.MINUTES);
        Map<String, Object> r = new HashMap<>();
        r.put("code", code);
        r.put("content", "GDVERIFY:" + code);
        r.put("expireSeconds", 300);
        return R.ok(r);
    }

    @GetMapping("/messages")
    public R<PageResult<GdMessage>> messages(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "15") long pageSize) {
        return R.ok(PageResult.of(messageService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdMessage>()
                .eq(GdMessage::getMemberId, SecurityUtils.userId()).orderByDesc(GdMessage::getId))));
    }

    @PostMapping("/messages/read")
    public R<Void> read(@RequestParam(required = false) Long id) {
        messageService.update(new LambdaUpdateWrapper<GdMessage>().eq(GdMessage::getMemberId, SecurityUtils.userId())
                .eq(id != null, GdMessage::getId, id).set(GdMessage::getReadFlag, 1));
        return R.ok();
    }

    @GetMapping("/invite")
    public R<Map<String, Object>> invite() {
        Long uid = SecurityUtils.userId();
        GdMember m = memberService.getById(uid);
        List<GdInviteRecord> records = inviteService.list(new LambdaQueryWrapper<GdInviteRecord>().eq(GdInviteRecord::getInviterId, uid).orderByDesc(GdInviteRecord::getId).last("limit 50"));
        nameHelper.members(records, GdInviteRecord::getInviteeId, GdInviteRecord::setInviteeName);
        Map<String, Object> r = new HashMap<>();
        r.put("inviteCode", m.getInviteCode());
        r.put("nickname", m.getNickname());
        r.put("count", inviteService.count(new LambdaQueryWrapper<GdInviteRecord>().eq(GdInviteRecord::getInviterId, uid)));
        r.put("rewardCount", couponService.count(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getMemberId, uid).eq(GdMemberCoupon::getSource, 1)));
        r.put("records", records);
        r.put("rule", configService.get("gd.invite.rule", "邀请好友注册，双方各得 1 张免费畅玩券。"));
        return R.ok(r);
    }

    @PostMapping("/baseApply")
    public R<Void> apply(@RequestBody GdBaseApply a) {
        Long uid = SecurityUtils.userId();
        if (a.getBaseName() == null || a.getBaseName().isBlank() || a.getContact() == null || a.getPhone() == null || a.getAddress() == null)
            throw new BizException("请完整填写基地名称、联系人、电话和地址");
        complianceService.check(a.getBaseName(), a.getIntro());
        if (applyService.count(new LambdaQueryWrapper<GdBaseApply>().eq(GdBaseApply::getMemberId, uid).eq(GdBaseApply::getStatus, 0)) > 0)
            throw new BizException("您有待审核的申请，请耐心等待");
        a.setId(null);
        a.setMemberId(uid);
        a.setStatus(0);
        a.setAuditRemark(null);
        a.setAuditBy(null);
        a.setAuditTime(null);
        a.setBaseId(null);
        applyService.save(a);
        return R.okMsg("提交成功，平台将在 1-3 个工作日内完成审核");
    }

    @GetMapping("/baseApply")
    public R<List<GdBaseApply>> myApplies() {
        return R.ok(applyService.list(new LambdaQueryWrapper<GdBaseApply>().eq(GdBaseApply::getMemberId, SecurityUtils.userId()).orderByDesc(GdBaseApply::getId)));
    }

    @GetMapping("/points")
    public R<PageResult<GdPointLog>> points(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "15") long pageSize) {
        return R.ok(PageResult.of(pointLogService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdPointLog>()
                .eq(GdPointLog::getMemberId, SecurityUtils.userId()).orderByDesc(GdPointLog::getId))));
    }

    @GetMapping("/ranks")
    public R<List<GdRankLog>> ranks() {
        return R.ok(rankLogService.list(new LambdaQueryWrapper<GdRankLog>().eq(GdRankLog::getMemberId, SecurityUtils.userId()).orderByDesc(GdRankLog::getId).last("limit 30")));
    }
}
