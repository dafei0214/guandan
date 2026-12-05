package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** 储值余额：充值、消费、退款与流水 */
@Service
@RequiredArgsConstructor
public class BalanceService {
    public static final int T_RECHARGE = 1, T_GIFT = 2, T_CARD = 3, T_GOODS = 4, T_TABLE = 5, T_REFUND = 6, T_ADJUST = 7, T_RETURN = 8, T_COACH = 9, T_SHOP = 10;
    /** 支付渠道：余额 */
    public static final int CH_BALANCE = 4, CH_MOCK = 1, CH_OFFLINE = 3;
    private static final DateTimeFormatter NO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final GdMemberMapper memberMapper;
    private final GdBalanceLogMapper logMapper;
    private final GdRechargePlanMapper planMapper;
    private final GdRechargeOrderMapper rechargeMapper;
    private final GdCardOrderMapper cardOrderMapper;
    private final CardBizService cardBizService;
    private final NotifyService notifyService;
    private final ConfigService configService;
    private final PaymentCenterService paymentCenter;

    public boolean enabled() { return configService.getBool("gd.balance.enabled", true); }

    public BigDecimal balance(Long memberId) {
        GdMember m = memberMapper.selectById(memberId);
        return m == null || m.getBalance() == null ? BigDecimal.ZERO : m.getBalance();
    }

    public static String money(BigDecimal v) { return v == null ? "0.00" : v.setScale(2, RoundingMode.HALF_UP).toPlainString(); }

    /** 变动余额（扣减时条件更新防止扣成负数），写流水，返回变动后余额 */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal change(Long memberId, BigDecimal delta, int type, String bizNo, String remark) {
        if (delta == null) throw new BizException("变动金额不能为 0");
        delta = delta.setScale(2, RoundingMode.HALF_UP);
        if (delta.signum() == 0) throw new BizException("变动金额不能为 0");
        LambdaUpdateWrapper<GdMember> uw = new LambdaUpdateWrapper<GdMember>().eq(GdMember::getId, memberId)
                .setSql("balance = IFNULL(balance,0) + " + delta.toPlainString());
        if (delta.signum() < 0) uw.apply("IFNULL(balance,0) >= {0}", delta.negate());
        if (memberMapper.update(null, uw) == 0) throw new BizException(delta.signum() < 0 ? "余额不足，当前余额 ¥" + money(balance(memberId)) : "会员不存在");
        BigDecimal after = balance(memberId);
        GdBalanceLog l = new GdBalanceLog();
        l.setMemberId(memberId); l.setChangeAmount(delta); l.setAfterAmount(after); l.setBizType(type); l.setBizNo(bizNo); l.setRemark(remark);
        logMapper.insert(l);
        return after;
    }

    /** 余额支付 */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal pay(Long memberId, BigDecimal amount, int type, String bizNo, String remark) {
        if (!enabled()) throw new BizException("储值功能未开启");
        if (amount == null || amount.signum() <= 0) throw new BizException("支付金额有误");
        return change(memberId, amount.negate(), type, bizNo, remark);
    }

    public List<GdRechargePlan> plans() {
        return planMapper.selectList(new LambdaQueryWrapper<GdRechargePlan>().eq(GdRechargePlan::getStatus, 0).orderByAsc(GdRechargePlan::getSort).orderByAsc(GdRechargePlan::getPayAmount));
    }

    /** 创建充值订单：选套餐或自定义金额 */
    public GdRechargeOrder createRecharge(Long memberId, Long planId, BigDecimal custom) {
        if (!enabled()) throw new BizException("储值功能未开启");
        GdRechargeOrder o = new GdRechargeOrder();
        if (planId != null) {
            GdRechargePlan p = planMapper.selectById(planId);
            if (p == null || p.getStatus() != 0) throw new BizException("充值套餐不存在或已下架");
            o.setPlanId(p.getId()); o.setPlanName(p.getName()); o.setPayAmount(p.getPayAmount());
            o.setGiftAmount(p.getGiftAmount() == null ? BigDecimal.ZERO : p.getGiftAmount());
        } else {
            BigDecimal min = BigDecimal.valueOf(configService.getLong("gd.balance.minRecharge", 10));
            if (custom == null || custom.compareTo(min) < 0) throw new BizException("自定义充值最低 ¥" + min);
            o.setPlanName("自定义充值"); o.setPayAmount(custom.setScale(2, RoundingMode.HALF_UP)); o.setGiftAmount(BigDecimal.ZERO);
        }
        BigDecimal max = BigDecimal.valueOf(configService.getLong("gd.balance.maxRecharge", 5000));
        if (o.getPayAmount().compareTo(max) > 0) throw new BizException("单笔充值不能超过 ¥" + max);
        o.setOrderNo("R" + LocalDateTime.now().format(NO) + String.format("%04d", new Random().nextInt(10000)));
        o.setMemberId(memberId); o.setPayStatus(0);
        rechargeMapper.insert(o);
        return o;
    }

    /** 充值支付成功（幂等：仅待支付可入账） */
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal rechargePaid(String orderNo, Long memberId, int channel, String transactionNo) {
        GdRechargeOrder o = rechargeMapper.selectOne(new LambdaQueryWrapper<GdRechargeOrder>().eq(GdRechargeOrder::getOrderNo, orderNo));
        if (o == null || (memberId != null && !o.getMemberId().equals(memberId))) throw new BizException("订单不存在");
        int n = rechargeMapper.update(null, new LambdaUpdateWrapper<GdRechargeOrder>().eq(GdRechargeOrder::getId, o.getId()).eq(GdRechargeOrder::getPayStatus, 0)
                .set(GdRechargeOrder::getPayStatus, 1).set(GdRechargeOrder::getPayChannel, channel)
                .set(GdRechargeOrder::getPayTime, LocalDateTime.now()).set(GdRechargeOrder::getTransactionNo, transactionNo));
        if (n == 0) throw new BizException("订单已处理");
        BigDecimal after = change(o.getMemberId(), o.getPayAmount(), T_RECHARGE, orderNo, "充值【" + o.getPlanName() + "】");
        if (o.getGiftAmount() != null && o.getGiftAmount().signum() > 0)
            after = change(o.getMemberId(), o.getGiftAmount(), T_GIFT, orderNo, "充值赠送【" + o.getPlanName() + "】");
        // 储值充值本身不发推广奖励（eligibleForPromo=false），避免消费余额时重复计算
        paymentCenter.recordPaid("P" + orderNo, PaymentCenterService.BIZ_RECHARGE, o.getId(),
                "储值充值：" + o.getPlanName(), o.getMemberId(), o.getPayAmount(), BigDecimal.ZERO, o.getPayAmount(),
                null, channel, transactionNo, channel == CH_OFFLINE, false);
        notifyService.send(o.getMemberId(), NotifyService.TYPE_SYSTEM, "充值成功", "充值 ¥" + money(o.getPayAmount())
                + (o.getGiftAmount() != null && o.getGiftAmount().signum() > 0 ? "，赠送 ¥" + money(o.getGiftAmount()) : "") + "，当前余额 ¥" + money(after), o.getId(), true);
        return after;
    }

    /** 充值退款：退回本金、扣回赠送；要求这笔充值（本金+赠送）尚未被消费 */
    @Transactional(rollbackFor = Exception.class)
    public void refundRecharge(Long orderId, String reason) {
        GdRechargeOrder o = rechargeMapper.selectById(orderId);
        if (o == null || o.getPayStatus() != 1) throw new BizException("只有已支付的充值订单可以退款");
        BigDecimal total = o.getPayAmount().add(o.getGiftAmount() == null ? BigDecimal.ZERO : o.getGiftAmount());
        if (balance(o.getMemberId()).compareTo(total) < 0) throw new BizException("会员当前余额 ¥" + money(balance(o.getMemberId())) + " 少于本笔到账 ¥" + money(total) + "，已消费的充值不能原路退款，可用“调整余额”处理");
        int n = rechargeMapper.update(null, new LambdaUpdateWrapper<GdRechargeOrder>().eq(GdRechargeOrder::getId, orderId).eq(GdRechargeOrder::getPayStatus, 1)
                .set(GdRechargeOrder::getPayStatus, 3).set(GdRechargeOrder::getRefundAmount, o.getPayAmount())
                .set(GdRechargeOrder::getRefundTime, LocalDateTime.now()).set(GdRechargeOrder::getRefundReason, reason));
        if (n == 0) throw new BizException("订单已处理");
        change(o.getMemberId(), total.negate(), T_REFUND, o.getOrderNo(), "充值退款：退回本金 ¥" + money(o.getPayAmount()) + "，扣回赠送 ¥" + money(o.getGiftAmount()));
        paymentCenter.recordRefund("P" + o.getOrderNo(), reason);
        notifyService.send(o.getMemberId(), NotifyService.TYPE_SYSTEM, "充值已退款", "充值订单 " + o.getOrderNo() + " 已退款，¥" + money(o.getPayAmount()) + " 原路退回" + (reason == null ? "" : "（" + reason + "）"), o.getId(), true);
    }

    /** 余额支付开卡订单（含拼团订单） */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberCard payCardOrder(Long memberId, String orderNo) {
        GdCardOrder o = cardOrderMapper.selectOne(new LambdaQueryWrapper<GdCardOrder>().eq(GdCardOrder::getOrderNo, orderNo));
        if (o == null || !o.getMemberId().equals(memberId)) throw new BizException("订单不存在");
        if (o.getPayStatus() != 0) throw new BizException("订单状态不是待支付");
        pay(memberId, o.getAmount(), T_CARD, orderNo, "开卡：" + o.getCardName());
        return cardBizService.paySuccess(orderNo, CH_BALANCE, "BAL" + System.currentTimeMillis());
    }

    /** 钱包概要 */
    public Map<String, Object> wallet(Long memberId) {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("enabled", enabled());
        r.put("balance", balance(memberId));
        r.put("plans", plans());
        r.put("minRecharge", configService.getLong("gd.balance.minRecharge", 10));
        return r;
    }
}
