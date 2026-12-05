package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.GdPaymentOrder;
import com.guandan.biz.event.OrderPaidEvent;
import com.guandan.biz.event.OrderRefundedEvent;
import com.guandan.biz.mapper.GdPaymentOrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 统一支付事件中心（M15）：
 * 1. 所有 7 类业务订单支付成功统一写入 gd_payment_order 并发布 OrderPaidEvent
 * 2. 所有业务退款统一回写 gd_payment_order 并发布 OrderRefundedEvent
 * 3. 提供按业务类型、支付渠道的对账汇总视图（预留微信支付 V3 网关回调/退款通道接口）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentCenterService {
    public static final int BIZ_EVENT = 1;
    public static final int BIZ_MERCHANT = 2;
    public static final int BIZ_CARD = 3;
    public static final int BIZ_COACH = 4;
    public static final int BIZ_SHOP = 5;
    public static final int BIZ_TABLE_FEE = 6;
    public static final int BIZ_RECHARGE = 7;

    private static final Map<Integer, String> BIZ_NAMES = Map.of(
            1, "赛事报名", 2, "商家商品", 3, "会员开卡",
            4, "陪打预约", 5, "供应商城", 6, "牌桌台费", 7, "储值充值"
    );
    private static final Map<Integer, String> CH_NAMES = Map.of(
            1, "模拟支付", 2, "微信支付", 3, "线下收款", 4, "余额支付"
    );

    private final GdPaymentOrderMapper payOrderMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final RealAuthComplianceService complianceService;

    /** 幂等写入已支付流水并发布 OrderPaidEvent */
    public GdPaymentOrder recordPaid(String orderNo, int bizType, Long bizId, String bizTitle,
                                     Long memberId, BigDecimal feeAmount, BigDecimal discountAmount,
                                     BigDecimal payAmount, String couponIds, int payChannel,
                                     String txId, boolean offline, boolean eligibleForPromo) {
        BigDecimal fee = feeAmount == null ? BigDecimal.ZERO : feeAmount;
        BigDecimal disc = discountAmount == null ? BigDecimal.ZERO : discountAmount;
        BigDecimal pay = payAmount == null ? BigDecimal.ZERO : payAmount;
        String safeTitle = bizTitle == null ? BIZ_NAMES.getOrDefault(bizType, "业务订单") : (bizTitle.length() > 118 ? bizTitle.substring(0, 118) : bizTitle);
        if (memberId != null && pay.compareTo(BigDecimal.ZERO) > 0) {
            complianceService.assertCanConsume(memberId, safeTitle);
        }

        GdPaymentOrder exist = payOrderMapper.selectOne(new LambdaQueryWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, orderNo));
        if (exist != null) {
            if (Integer.valueOf(1).equals(exist.getPayStatus())) {
                return exist;
            }
            exist.setPayStatus(1);
            exist.setPayChannel(payChannel);
            exist.setTransactionId(uniqueTxId(txId, orderNo, exist.getId()));
            exist.setPayTime(LocalDateTime.now());
            payOrderMapper.updateById(exist);
        } else {
            exist = new GdPaymentOrder();
            exist.setOrderNo(orderNo);
            exist.setBizType(bizType);
            exist.setBizId(bizId == null ? 0L : bizId);
            exist.setBizTitle(safeTitle);
            exist.setMemberId(memberId);
            exist.setFeeAmount(fee);
            exist.setDiscountAmount(disc);
            exist.setPayAmount(pay);
            exist.setCouponIds(couponIds);
            exist.setPayStatus(1);
            exist.setPayChannel(payChannel);
            exist.setTransactionId(uniqueTxId(txId, orderNo, null));
            exist.setPayTime(LocalDateTime.now());
            payOrderMapper.insert(exist);
        }
        publishPaid(orderNo, memberId, bizType, bizId, safeTitle, pay, payChannel, offline, eligibleForPromo);
        return exist;
    }

    /** 仅发布已支付事件（适用于已自行更新 gd_payment_order 的赛事报名） */
    public void publishPaid(String orderNo, Long memberId, int bizType, Long bizId, String bizTitle,
                            BigDecimal payAmount, int payChannel, boolean offline, boolean eligibleForPromo) {
        eventPublisher.publishEvent(new OrderPaidEvent(
                orderNo, memberId, bizType, bizId == null ? 0L : bizId, bizTitle,
                payAmount == null ? BigDecimal.ZERO : payAmount, payChannel, offline, eligibleForPromo
        ));
    }

    /** 更新统一流水为已退款并发布 OrderRefundedEvent（幂等） */
    public void recordRefund(String orderNo, String reason) {
        GdPaymentOrder exist = payOrderMapper.selectOne(new LambdaQueryWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, orderNo));
        if (exist == null) {
            eventPublisher.publishEvent(new OrderRefundedEvent(orderNo, null, 0, 0L, BigDecimal.ZERO, reason));
            return;
        }
        int updated = payOrderMapper.update(null, new LambdaUpdateWrapper<GdPaymentOrder>()
                .eq(GdPaymentOrder::getId, exist.getId())
                .ne(GdPaymentOrder::getPayStatus, 3)
                .set(GdPaymentOrder::getPayStatus, 3)
                .set(GdPaymentOrder::getRefundTime, LocalDateTime.now())
                .set(GdPaymentOrder::getRefundReason, reason == null ? "已退款" : (reason.length() > 250 ? reason.substring(0, 250) : reason)));
        if (updated > 0) {
            publishRefunded(exist.getOrderNo(), exist.getMemberId(), exist.getBizType(), exist.getBizId(), exist.getPayAmount(), reason);
        }
    }

    /** 仅发布退款事件（适用于已自行更新 gd_payment_order 的赛事退款） */
    public void publishRefunded(String orderNo, Long memberId, int bizType, Long bizId, BigDecimal refundAmount, String reason) {
        eventPublisher.publishEvent(new OrderRefundedEvent(
                orderNo, memberId, bizType, bizId == null ? 0L : bizId,
                refundAmount == null ? BigDecimal.ZERO : refundAmount, reason
        ));
    }

    /** 预留微信支付 V3 网关退款通道钩子（演示环境记录日志并返回模拟成功） */
    public String refundGatewayStub(GdPaymentOrder order, String reason) {
        log.info("[PayGateway-Stub] orderNo={} channel={} amount={} reason={}", order.getOrderNo(), order.getPayChannel(), order.getPayAmount(), reason);
        return "MOCK_REFUND_" + order.getOrderNo();
    }

    private String uniqueTxId(String txId, String orderNo, Long selfId) {
        String base = (txId == null || txId.isBlank()) ? ("TX_" + orderNo) : txId.trim();
        if (base.length() > 76) base = base.substring(0, 76);
        Long cnt = payOrderMapper.selectCount(new LambdaQueryWrapper<GdPaymentOrder>()
                .eq(GdPaymentOrder::getTransactionId, base)
                .ne(selfId != null, GdPaymentOrder::getId, selfId));
        if (cnt != null && cnt > 0) {
            String alt = base + "_" + orderNo;
            return alt.length() > 78 ? alt.substring(alt.length() - 78) : alt;
        }
        return base;
    }

    /** 统一对账汇总（按业务类型 & 支付渠道统计实收、退款、净入账） */
    public Map<String, Object> reconcile(LocalDate startDate, LocalDate endDate) {
        LambdaQueryWrapper<GdPaymentOrder> q = new LambdaQueryWrapper<>();
        if (startDate != null) q.ge(GdPaymentOrder::getCreateTime, startDate.atStartOfDay());
        if (endDate != null) q.lt(GdPaymentOrder::getCreateTime, endDate.plusDays(1).atStartOfDay());
        List<GdPaymentOrder> all = payOrderMapper.selectList(q);

        BigDecimal totalPaid = BigDecimal.ZERO, totalRefund = BigDecimal.ZERO, totalDiscount = BigDecimal.ZERO, consumerPaid = BigDecimal.ZERO;
        long paidCount = 0, refundCount = 0, pendingRefundCount = 0, unpaidCount = 0;

        Map<Integer, long[]> bizCnt = new TreeMap<>();
        Map<Integer, BigDecimal[]> bizAmt = new TreeMap<>();
        Map<Integer, long[]> chCnt = new TreeMap<>();
        Map<Integer, BigDecimal[]> chAmt = new TreeMap<>();

        for (GdPaymentOrder o : all) {
            int st = o.getPayStatus() == null ? 0 : o.getPayStatus();
            int bt = o.getBizType() == null ? 1 : o.getBizType();
            int ch = o.getPayChannel() == null ? 1 : o.getPayChannel();
            BigDecimal amt = o.getPayAmount() == null ? BigDecimal.ZERO : o.getPayAmount();
            BigDecimal disc = o.getDiscountAmount() == null ? BigDecimal.ZERO : o.getDiscountAmount();

            if (st == 0) { unpaidCount++; continue; }
            if (st == 4) continue;
            if (st == 2) pendingRefundCount++;

            // 1已支付 / 2退款审核中 / 3已退款 都曾发生收款
            paidCount++;
            totalPaid = totalPaid.add(amt);
            totalDiscount = totalDiscount.add(disc);
            if (bt != BIZ_RECHARGE) consumerPaid = consumerPaid.add(amt);

            bizCnt.computeIfAbsent(bt, k -> new long[2])[0]++;
            BigDecimal[] ba = bizAmt.computeIfAbsent(bt, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            ba[0] = ba[0].add(amt);

            chCnt.computeIfAbsent(ch, k -> new long[2])[0]++;
            BigDecimal[] ca = chAmt.computeIfAbsent(ch, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            ca[0] = ca[0].add(amt);

            if (st == 3) {
                refundCount++;
                totalRefund = totalRefund.add(amt);
                bizCnt.get(bt)[1]++;
                ba[1] = ba[1].add(amt);
                chCnt.get(ch)[1]++;
                ca[1] = ca[1].add(amt);
            }
        }

        List<Map<String, Object>> byBiz = new ArrayList<>();
        for (int bt : BIZ_NAMES.keySet().stream().sorted().toList()) {
            long[] c = bizCnt.getOrDefault(bt, new long[2]);
            BigDecimal[] a = bizAmt.getOrDefault(bt, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("bizType", bt);
            row.put("name", BIZ_NAMES.get(bt));
            row.put("paidCount", c[0]);
            row.put("paidAmount", a[0]);
            row.put("refundCount", c[1]);
            row.put("refundAmount", a[1]);
            row.put("netAmount", a[0].subtract(a[1]));
            row.put("promoEligible", bt != BIZ_RECHARGE);
            byBiz.add(row);
        }

        List<Map<String, Object>> byChannel = new ArrayList<>();
        for (int ch : CH_NAMES.keySet().stream().sorted().toList()) {
            long[] c = chCnt.getOrDefault(ch, new long[2]);
            BigDecimal[] a = chAmt.getOrDefault(ch, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("channel", ch);
            row.put("name", CH_NAMES.get(ch));
            row.put("paidCount", c[0]);
            row.put("paidAmount", a[0]);
            row.put("refundCount", c[1]);
            row.put("refundAmount", a[1]);
            row.put("netAmount", a[0].subtract(a[1]));
            byChannel.add(row);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("paidCount", paidCount);
        res.put("totalPaid", totalPaid);
        res.put("consumerPaid", consumerPaid);
        res.put("refundCount", refundCount);
        res.put("totalRefund", totalRefund);
        res.put("netAmount", totalPaid.subtract(totalRefund));
        res.put("totalDiscount", totalDiscount);
        res.put("pendingRefundCount", pendingRefundCount);
        res.put("unpaidCount", unpaidCount);
        res.put("gatewayMode", "MOCK（已预留微信支付 V3 对账单接口）");
        res.put("byBiz", byBiz);
        res.put("byChannel", byChannel);
        return res;
    }
}
