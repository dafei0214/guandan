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
import org.springframework.jdbc.core.JdbcTemplate;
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
    private final JdbcTemplate jdbc;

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

    /** 统一对账汇总（SQL GROUP BY 聚合，避免全表加载内存） */
    public Map<String, Object> reconcile(LocalDate startDate, LocalDate endDate) {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (startDate != null) { where.append(" AND create_time >= ?"); args.add(startDate.atStartOfDay()); }
        if (endDate != null) { where.append(" AND create_time < ?"); args.add(endDate.plusDays(1).atStartOfDay()); }
        Object[] p = args.toArray();

        Map<String, Object> tot = jdbc.queryForMap(
                "SELECT " +
                "SUM(CASE WHEN IFNULL(pay_status,0)=0 THEN 1 ELSE 0 END) unpaid_cnt, " +
                "SUM(CASE WHEN pay_status=2 THEN 1 ELSE 0 END) pending_ref_cnt, " +
                "SUM(CASE WHEN pay_status IN (1,2,3) THEN 1 ELSE 0 END) paid_cnt, " +
                "IFNULL(SUM(CASE WHEN pay_status IN (1,2,3) THEN pay_amount ELSE 0 END),0) total_paid, " +
                "IFNULL(SUM(CASE WHEN pay_status IN (1,2,3) THEN discount_amount ELSE 0 END),0) total_disc, " +
                "IFNULL(SUM(CASE WHEN pay_status IN (1,2,3) AND IFNULL(biz_type,1)<>7 THEN pay_amount ELSE 0 END),0) consumer_paid, " +
                "SUM(CASE WHEN pay_status=3 THEN 1 ELSE 0 END) ref_cnt, " +
                "IFNULL(SUM(CASE WHEN pay_status=3 THEN pay_amount ELSE 0 END),0) total_ref " +
                "FROM gd_payment_order" + where, p);

        Map<Integer, Map<String, Object>> bizMap = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT IFNULL(biz_type,1) k, COUNT(*) paid_cnt, IFNULL(SUM(pay_amount),0) paid_amt, " +
                "SUM(CASE WHEN pay_status=3 THEN 1 ELSE 0 END) ref_cnt, " +
                "IFNULL(SUM(CASE WHEN pay_status=3 THEN pay_amount ELSE 0 END),0) ref_amt " +
                "FROM gd_payment_order" + where + " AND pay_status IN (1,2,3) GROUP BY IFNULL(biz_type,1)", p)) {
            bizMap.put(((Number) r.get("k")).intValue(), r);
        }

        Map<Integer, Map<String, Object>> chMap = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT IFNULL(pay_channel,1) k, COUNT(*) paid_cnt, IFNULL(SUM(pay_amount),0) paid_amt, " +
                "SUM(CASE WHEN pay_status=3 THEN 1 ELSE 0 END) ref_cnt, " +
                "IFNULL(SUM(CASE WHEN pay_status=3 THEN pay_amount ELSE 0 END),0) ref_amt " +
                "FROM gd_payment_order" + where + " AND pay_status IN (1,2,3) GROUP BY IFNULL(pay_channel,1)", p)) {
            chMap.put(((Number) r.get("k")).intValue(), r);
        }

        List<Map<String, Object>> byBiz = new ArrayList<>();
        for (int bt : BIZ_NAMES.keySet().stream().sorted().toList()) {
            Map<String, Object> m = bizMap.get(bt);
            BigDecimal pa = m == null ? BigDecimal.ZERO : toBd(m.get("paid_amt"));
            BigDecimal ra = m == null ? BigDecimal.ZERO : toBd(m.get("ref_amt"));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("bizType", bt);
            row.put("name", BIZ_NAMES.get(bt));
            row.put("paidCount", m == null ? 0L : toLong(m.get("paid_cnt")));
            row.put("paidAmount", pa);
            row.put("refundCount", m == null ? 0L : toLong(m.get("ref_cnt")));
            row.put("refundAmount", ra);
            row.put("netAmount", pa.subtract(ra));
            row.put("promoEligible", bt != BIZ_RECHARGE);
            byBiz.add(row);
        }

        List<Map<String, Object>> byChannel = new ArrayList<>();
        for (int ch : CH_NAMES.keySet().stream().sorted().toList()) {
            Map<String, Object> m = chMap.get(ch);
            BigDecimal pa = m == null ? BigDecimal.ZERO : toBd(m.get("paid_amt"));
            BigDecimal ra = m == null ? BigDecimal.ZERO : toBd(m.get("ref_amt"));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("channel", ch);
            row.put("name", CH_NAMES.get(ch));
            row.put("paidCount", m == null ? 0L : toLong(m.get("paid_cnt")));
            row.put("paidAmount", pa);
            row.put("refundCount", m == null ? 0L : toLong(m.get("ref_cnt")));
            row.put("refundAmount", ra);
            row.put("netAmount", pa.subtract(ra));
            byChannel.add(row);
        }

        BigDecimal totalPaid = toBd(tot.get("total_paid"));
        BigDecimal totalRefund = toBd(tot.get("total_ref"));
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("paidCount", toLong(tot.get("paid_cnt")));
        res.put("totalPaid", totalPaid);
        res.put("consumerPaid", toBd(tot.get("consumer_paid")));
        res.put("refundCount", toLong(tot.get("ref_cnt")));
        res.put("totalRefund", totalRefund);
        res.put("netAmount", totalPaid.subtract(totalRefund));
        res.put("totalDiscount", toBd(tot.get("total_disc")));
        res.put("pendingRefundCount", toLong(tot.get("pending_ref_cnt")));
        res.put("unpaidCount", toLong(tot.get("unpaid_cnt")));
        res.put("gatewayMode", "MOCK（已预留微信支付 V3 对账单接口）");
        res.put("byBiz", byBiz);
        res.put("byChannel", byChannel);
        return res;
    }

    private static long toLong(Object v) { return v == null ? 0L : ((Number) v).longValue(); }
    private static BigDecimal toBd(Object v) { return v == null ? BigDecimal.ZERO : (v instanceof BigDecimal b ? b : new BigDecimal(String.valueOf(v))); }
}
