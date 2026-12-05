package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Random;

/**
 * 会员卡：开卡下单、支付（模拟/微信支付预留）、发卡、核销扣次。
 * 合规说明：会员卡仅用于兑换场地免费次数，不支持提现、转赠或兑换现金。
 */
@Service
@RequiredArgsConstructor
public class CardBizService {
    public static final int WAY_SCAN = 1, WAY_ADMIN = 2;
    public static final int TYPE_CARD = 1, TYPE_COUPON = 2;
    private static final DateTimeFormatter NO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final GdCardTypeMapper cardTypeMapper;
    private final GdCardOrderMapper orderMapper;
    private final GdMemberCardMapper memberCardMapper;
    private final GdMemberCouponMapper couponMapper;
    private final GdVerifyRecordMapper verifyMapper;
    private final GdBaseMapper baseMapper;
    private final NotifyService notifyService;
    private final PaymentCenterService paymentCenter;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private GroupBuyService groupBuyService;

    @Transactional(rollbackFor = Exception.class)
    public GdCardOrder createOrder(Long memberId, Long cardTypeId, Long baseId) {
        GdCardType t = cardTypeMapper.selectById(cardTypeId);
        if (t == null || t.getStatus() != 0) throw new BizException("会员卡类型不存在或已下架");
        GdBase b = baseMapper.selectById(baseId);
        if (b == null || b.getStatus() != 0) throw new BizException("请选择营业中的基地");
        GdCardOrder o = new GdCardOrder();
        o.setOrderNo("GD" + LocalDateTime.now().format(NO) + String.format("%04d", new Random().nextInt(10000)));
        o.setMemberId(memberId);
        o.setCardTypeId(cardTypeId);
        o.setCardName(t.getName());
        o.setBaseId(baseId);
        o.setAmount(t.getPrice());
        o.setPayStatus(0);
        orderMapper.insert(o);
        return o;
    }

    /** 支付成功回调（模拟支付直接调用；接入微信支付后由支付回调调用） */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberCard paySuccess(String orderNo, int channel, String transactionNo) {
        GdCardOrder o = orderMapper.selectOne(new LambdaQueryWrapper<GdCardOrder>().eq(GdCardOrder::getOrderNo, orderNo));
        if (o == null) throw new BizException("订单不存在");
        if (o.getPayStatus() != 0) throw new BizException("订单状态不是待支付");
        int n = orderMapper.update(null, new LambdaUpdateWrapper<GdCardOrder>().eq(GdCardOrder::getId, o.getId()).eq(GdCardOrder::getPayStatus, 0)
                .set(GdCardOrder::getPayStatus, 1).set(GdCardOrder::getPayChannel, channel)
                .set(GdCardOrder::getPayTime, LocalDateTime.now()).set(GdCardOrder::getTransactionNo, transactionNo));
        if (n == 0) throw new BizException("订单已处理");
        paymentCenter.recordPaid("P" + orderNo, PaymentCenterService.BIZ_CARD, o.getId(),
                "会员开卡：" + o.getCardName(), o.getMemberId(), o.getAmount(), java.math.BigDecimal.ZERO, o.getAmount(),
                null, channel, transactionNo, channel == BalanceService.CH_OFFLINE, true);
        // 拼团订单：支付后占位，成团时统一发卡
        if (o.getTeamId() != null) return groupBuyService.onPaid(orderMapper.selectById(o.getId()));
        return issueCard(o);
    }

    /** 按订单发卡并通知 */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberCard issueCard(GdCardOrder o) {
        GdCardType t = cardTypeMapper.selectById(o.getCardTypeId());
        GdMemberCard c = new GdMemberCard();
        c.setCardNo("C" + System.currentTimeMillis() + String.format("%03d", new Random().nextInt(1000)));
        c.setMemberId(o.getMemberId());
        c.setCardTypeId(o.getCardTypeId());
        c.setCardName(o.getCardName());
        c.setBaseId(o.getBaseId());
        boolean unlimited = Integer.valueOf(1).equals(t.getUnlimitedFlag());
        c.setTotalTimes(unlimited ? 9999 : t.getFreeTimes());
        c.setRemainTimes(unlimited ? 9999 : t.getFreeTimes());
        c.setUnlimitedFlag(unlimited ? 1 : 0);
        c.setExpireTime(LocalDateTime.now().plusDays(t.getValidDays()));
        c.setStatus(0);
        c.setOrderId(o.getId());
        memberCardMapper.insert(c);
        GdBase b = baseMapper.selectById(o.getBaseId());
        String benefit = unlimited
                ? ("有效期内（" + t.getValidDays() + " 天）不限次到场训练（自带茶）。")
                : ("含 " + t.getFreeTimes() + " 次免费畅玩。");
        notifyService.send(o.getMemberId(), NotifyService.TYPE_SYSTEM, "会员卡开通成功",
                "您已开通【" + o.getCardName() + "】，适用基地：" + (b == null ? "-" : b.getName()) + "，" + benefit, c.getId(), true);
        return c;
    }

    /** 会员卡扣次 */
    @Transactional(rollbackFor = Exception.class)
    public GdVerifyRecord verifyCard(Long memberCardId, int times, int way, Long operatorBaseId, String operator, String remark) {
        if (times <= 0) throw new BizException("扣减次数必须大于 0");
        GdMemberCard c = memberCardMapper.selectById(memberCardId);
        if (c == null) throw new BizException("会员卡不存在");
        if (c.getStatus() != 0) throw new BizException("会员卡不可用（已用完/过期/冻结）");
        if (c.getExpireTime() != null && c.getExpireTime().isBefore(LocalDateTime.now())) throw new BizException("会员卡已过期");
        if (operatorBaseId != null && !operatorBaseId.equals(c.getBaseId())) throw new BizException("该会员卡不适用于本基地");
        boolean unlimited = Integer.valueOf(1).equals(c.getUnlimitedFlag());
        GdMemberCard after = c;
        if (!unlimited) {
            int n = memberCardMapper.update(null, new LambdaUpdateWrapper<GdMemberCard>().eq(GdMemberCard::getId, c.getId())
                    .ge(GdMemberCard::getRemainTimes, times).setSql("remain_times = remain_times - " + times));
            if (n == 0) throw new BizException("剩余次数不足");
            after = memberCardMapper.selectById(c.getId());
            if (after.getRemainTimes() <= 0) {
                GdMemberCard u = new GdMemberCard(); u.setId(c.getId()); u.setStatus(1); memberCardMapper.updateById(u);
            }
        }
        GdVerifyRecord r = new GdVerifyRecord();
        r.setMemberId(c.getMemberId());
        r.setMemberCardId(c.getId());
        r.setBaseId(c.getBaseId());
        r.setVerifyType(TYPE_CARD);
        r.setVerifyWay(way);
        r.setTimes(times);
        r.setOperatorName(operator);
        r.setRemark(remark);
        r.setStatus(0);
        verifyMapper.insert(r);
        String msg = unlimited
                ? ("【" + c.getCardName() + "】本次到场核销成功（有效期内不限次·自带茶）。")
                : ("【" + c.getCardName() + "】本次扣减 " + times + " 次，剩余 " + after.getRemainTimes() + " 次。");
        notifyService.send(c.getMemberId(), NotifyService.TYPE_VERIFY, "会员卡核销成功", msg, r.getId(), false);
        return r;
    }

    /** 撤销核销：会员卡退回次数 / 免费券恢复为未使用，记录撤销信息并通知会员 */
    @Transactional(rollbackFor = Exception.class)
    public void revoke(Long recordId, String reason, String operator) {
        GdVerifyRecord r = verifyMapper.selectById(recordId);
        if (r == null) throw new BizException("核销记录不存在");
        int n = verifyMapper.update(null, new LambdaUpdateWrapper<GdVerifyRecord>().eq(GdVerifyRecord::getId, recordId)
                .and(w -> w.eq(GdVerifyRecord::getStatus, 0).or().isNull(GdVerifyRecord::getStatus))
                .set(GdVerifyRecord::getStatus, 1).set(GdVerifyRecord::getRevokeBy, operator)
                .set(GdVerifyRecord::getRevokeTime, LocalDateTime.now()).set(GdVerifyRecord::getRevokeReason, reason));
        if (n == 0) throw new BizException("该核销记录已撤销");
        String item;
        if (r.getMemberCardId() != null) {
            GdMemberCard c = memberCardMapper.selectById(r.getMemberCardId());
            if (c == null) throw new BizException("会员卡不存在，无法退回次数");
            if (Integer.valueOf(1).equals(c.getUnlimitedFlag())) {
                item = "【" + c.getCardName() + "】到场记录已撤销（不限次卡无需退次）";
            } else {
                memberCardMapper.update(null, new LambdaUpdateWrapper<GdMemberCard>().eq(GdMemberCard::getId, c.getId())
                        .setSql("remain_times = LEAST(remain_times + " + r.getTimes() + ", total_times)"));
                if (c.getStatus() == 1 && (c.getExpireTime() == null || c.getExpireTime().isAfter(LocalDateTime.now()))) {
                    GdMemberCard u = new GdMemberCard(); u.setId(c.getId()); u.setStatus(0); memberCardMapper.updateById(u);
                }
                item = "【" + c.getCardName() + "】已退回 " + r.getTimes() + " 次";
            }
        } else {
            GdMemberCoupon c = couponMapper.selectById(r.getCouponId());
            if (c == null) throw new BizException("优惠券不存在，无法恢复");
            boolean expired = c.getExpireTime() != null && c.getExpireTime().isBefore(LocalDateTime.now());
            couponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getId, c.getId())
                    .set(GdMemberCoupon::getStatus, expired ? 2 : 0).set(GdMemberCoupon::getUseTime, null).set(GdMemberCoupon::getUseBaseId, null));
            item = "【" + c.getCouponName() + "】已恢复" + (expired ? "（已过期）" : "为未使用");
        }
        notifyService.send(r.getMemberId(), NotifyService.TYPE_VERIFY, "核销已撤销", item + "。原因：" + (reason == null ? "-" : reason), r.getId(), false);
    }

    /** 后台调整会员卡剩余次数（delta 为正增加、为负减少），剩余次数超出总次数时同步提升总次数 */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberCard adjustTimes(Long cardId, int delta, String reason) {
        if (delta == 0) throw new BizException("调整次数不能为 0");
        GdMemberCard c = memberCardMapper.selectById(cardId);
        if (c == null) throw new BizException("会员卡不存在");
        if (Integer.valueOf(1).equals(c.getUnlimitedFlag())) {
            throw new BizException("不限次场馆卡无需调整次数，请修改到期时间或状态");
        }
        LambdaUpdateWrapper<GdMemberCard> uw = new LambdaUpdateWrapper<GdMemberCard>()
                .eq(GdMemberCard::getId, cardId)
                .setSql("total_times = GREATEST(IFNULL(total_times,0), IFNULL(remain_times,0) + (" + delta + ")), remain_times = IFNULL(remain_times,0) + (" + delta + ")");
        if (delta < 0) {
            uw.apply("IFNULL(remain_times,0) >= {0}", -delta);
        } else {
            uw.set(GdMemberCard::getRemindLow, 0);
        }
        if (memberCardMapper.update(null, uw) == 0) {
            throw new BizException("调整后剩余次数不能小于 0");
        }
        GdMemberCard after = memberCardMapper.selectById(cardId);
        int remain = after.getRemainTimes();
        if (remain == 0 && Integer.valueOf(0).equals(after.getStatus())) {
            memberCardMapper.update(null, new LambdaUpdateWrapper<GdMemberCard>().eq(GdMemberCard::getId, cardId).set(GdMemberCard::getStatus, 1));
        } else if (remain > 0 && Integer.valueOf(1).equals(after.getStatus())) {
            memberCardMapper.update(null, new LambdaUpdateWrapper<GdMemberCard>().eq(GdMemberCard::getId, cardId).set(GdMemberCard::getStatus, 0));
        }
        notifyService.send(c.getMemberId(), NotifyService.TYPE_SYSTEM, "会员卡次数调整",
                "【" + c.getCardName() + "】剩余次数" + (delta > 0 ? "增加 " : "减少 ") + Math.abs(delta) + " 次，当前剩余 " + remain + " 次。" + (reason == null || reason.isBlank() ? "" : "说明：" + reason), cardId, false);
        return memberCardMapper.selectById(cardId);
    }

    /** 免费券核销 */
    @Transactional(rollbackFor = Exception.class)
    public GdVerifyRecord verifyCoupon(Long couponId, Long baseId, int way, String operator, String remark) {
        GdMemberCoupon c = couponMapper.selectById(couponId);
        if (c == null) throw new BizException("优惠券不存在");
        if (c.getStatus() != 0) throw new BizException("优惠券已使用或已过期");
        if (c.getExpireTime().isBefore(LocalDateTime.now())) throw new BizException("优惠券已过期");
        if (c.getBaseId() != null && baseId != null && !c.getBaseId().equals(baseId)) throw new BizException("该优惠券不适用于本基地");
        int n = couponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getId, couponId).eq(GdMemberCoupon::getStatus, 0)
                .set(GdMemberCoupon::getStatus, 1).set(GdMemberCoupon::getUseTime, LocalDateTime.now()).set(GdMemberCoupon::getUseBaseId, baseId));
        if (n == 0) throw new BizException("优惠券已被使用");
        GdVerifyRecord r = new GdVerifyRecord();
        r.setMemberId(c.getMemberId());
        r.setCouponId(couponId);
        r.setBaseId(baseId);
        r.setVerifyType(TYPE_COUPON);
        r.setVerifyWay(way);
        r.setTimes(c.getFreeTimes());
        r.setOperatorName(operator);
        r.setRemark(remark);
        r.setStatus(0);
        verifyMapper.insert(r);
        notifyService.send(c.getMemberId(), NotifyService.TYPE_VERIFY, "免费券核销成功", "【" + c.getCouponName() + "】已使用。", r.getId(), false);
        return r;
    }
}
