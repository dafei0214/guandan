package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.RedisCache;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 基地老板：扫码核销会员卡次数 / 免费券 */
@RestController
@RequestMapping("/api/app/owner")
@RequiredArgsConstructor
public class AppOwnerController {
    private final GdBaseService baseService;
    private final GdMemberService memberService;
    private final GdMemberCardService cardService;
    private final GdMemberCouponService couponService;
    private final GdVerifyRecordService verifyService;
    private final CardBizService cardBizService;
    private final NameHelper nameHelper;
    private final RedisCache redisCache;
    private final BookingService bookingService;
    private final TableFeeService tableFeeService;
    private final MerchantService merchantService;

    @Data
    public static class VerifyBody { private String code; private Long baseId; private Long memberCardId; private Long couponId; private Integer times; private Long bookingId; }

    private GdBase myBase(Long baseId) {
        GdBase b = baseService.getById(baseId);
        if (b == null || !SecurityUtils.userId().equals(b.getOwnerId())) throw new BizException(403, "您不是该基地负责人");
        return b;
    }

    private Long memberByCode(String code) {
        if (code == null) throw new BizException("请输入核销码");
        code = code.replace("GDVERIFY:", "").trim();
        String mid = redisCache.getStr(AppMineController.VERIFY_KEY + code);
        if (mid == null) throw new BizException("核销码无效或已过期，请让会员刷新");
        return Long.valueOf(mid);
    }

    /** 查询核销码对应会员在本基地可用的会员卡与免费券 */
    @PostMapping("/lookup")
    public R<Map<String, Object>> lookup(@RequestBody VerifyBody b) {
        GdBase base = myBase(b.getBaseId());
        Long mid = memberByCode(b.getCode());
        GdMember m = memberService.getById(mid);
        Map<String, Object> r = new HashMap<>();
        r.put("member", Map.of("id", m.getId(), "nickname", m.getNickname(), "phone", m.getPhone().replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2")));
        r.put("cards", cardService.list(new LambdaQueryWrapper<GdMemberCard>().eq(GdMemberCard::getMemberId, mid).eq(GdMemberCard::getBaseId, base.getId())
                .eq(GdMemberCard::getStatus, 0).gt(GdMemberCard::getRemainTimes, 0).gt(GdMemberCard::getExpireTime, LocalDateTime.now())));
        r.put("coupons", couponService.list(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getMemberId, mid).eq(GdMemberCoupon::getStatus, 0)
                .gt(GdMemberCoupon::getExpireTime, LocalDateTime.now()).and(w -> w.isNull(GdMemberCoupon::getBaseId).or().eq(GdMemberCoupon::getBaseId, base.getId()))));
        r.put("bookings", bookingService.todayOf(mid, base.getId()));
        return R.ok(r);
    }

    @PostMapping("/verify")
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public R<Void> verify(@RequestBody VerifyBody b) {
        GdBase base = myBase(b.getBaseId());
        Long mid = memberByCode(b.getCode());
        String op = SecurityUtils.get().getNickname() + "（" + base.getName() + "）";
        GdVerifyRecord rec = null;
        if (b.getMemberCardId() != null) {
            GdMemberCard c = cardService.getById(b.getMemberCardId());
            if (c == null || !c.getMemberId().equals(mid)) throw new BizException("会员卡与核销码不匹配");
            rec = cardBizService.verifyCard(c.getId(), b.getTimes() == null ? 1 : b.getTimes(), CardBizService.WAY_SCAN, base.getId(), op, "扫码核销");
        } else if (b.getCouponId() != null) {
            GdMemberCoupon c = couponService.getById(b.getCouponId());
            if (c == null || !c.getMemberId().equals(mid)) throw new BizException("优惠券与核销码不匹配");
            rec = cardBizService.verifyCoupon(c.getId(), base.getId(), CardBizService.WAY_SCAN, op, "扫码核销");
        } else if (b.getBookingId() == null) throw new BizException("请选择要核销的会员卡或优惠券");
        redisCache.delete(AppMineController.VERIFY_KEY + b.getCode().replace("GDVERIFY:", "").trim());
        if (b.getBookingId() != null) bookingService.checkIn(b.getBookingId(), mid, base.getId(), rec == null ? null : rec.getId(), op);
        return R.okMsg(b.getBookingId() == null ? "核销成功" : rec == null ? "已完成到店签到" : "核销成功，已完成到店签到");
    }

    @GetMapping("/records")
    public R<PageResult<GdVerifyRecord>> records(@RequestParam Long baseId, @RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "15") long pageSize) {
        myBase(baseId);
        Page<GdVerifyRecord> p = verifyService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdVerifyRecord>().eq(GdVerifyRecord::getBaseId, baseId).orderByDesc(GdVerifyRecord::getId));
        nameHelper.members(p.getRecords(), GdVerifyRecord::getMemberId, GdVerifyRecord::setMemberName);
        return R.ok(PageResult.of(p));
    }

    @Data
    public static class FeeBody { private Long baseId; private Integer mode; private java.math.BigDecimal qty; private Integer action; }

    /** 本基地近 3 天已到店的预约与台费状态 */
    @GetMapping("/fees")
    public R<Map<String, Object>> fees(@RequestParam Long baseId) {
        GdBase base = myBase(baseId);
        List<GdTableBooking> l = tableFeeService.recent(base.getId());
        bookingService.fillTable(l);
        nameHelper.members(l, GdTableBooking::getMemberId, GdTableBooking::setMemberName);
        Map<String, Object> r = new HashMap<>();
        r.put("bookings", l); r.put("feeMode", base.getFeeMode() == null ? 1 : base.getFeeMode()); r.put("gamePrice", base.getGamePrice());
        return R.ok(r);
    }

    /** 结算台费：action 1 让会员线上支付 / 3 线下已收 / 4 免收 */
    @PostMapping("/fees/{bookingId}")
    public R<GdTableBooking> settleFee(@PathVariable Long bookingId, @RequestBody FeeBody b) {
        GdBase base = myBase(b.getBaseId());
        GdMember me = memberService.getById(SecurityUtils.userId());
        return R.ok("已结算", tableFeeService.settle(bookingId, base.getId(), b.getMode(), b.getQty(), b.getAction() == null ? 1 : b.getAction(), me == null ? "馆长" : me.getNickname()));
    }

    /** 基地馆长核销在本基地使用的商家订单（含基地自营套餐） */
    @PostMapping("/goods-verify")
    public R<GdGoodsOrder> goodsVerify(@RequestBody FeeCode b) {
        GdBase base = myBase(b.getBaseId());
        GdMember me = memberService.getById(SecurityUtils.userId());
        return R.ok("核销成功", merchantService.verify(b.getCode(), null, base.getId(), (me == null ? "馆长" : me.getNickname()) + "（" + base.getName() + "）"));
    }

    @Data public static class FeeCode { private Long baseId; private String code; }
}
