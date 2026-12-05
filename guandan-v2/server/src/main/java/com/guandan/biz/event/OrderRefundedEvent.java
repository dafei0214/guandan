package com.guandan.biz.event;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

/** 统一订单退款事件（由 PaymentCenterService 发布，推广引擎用于取消/冲回掼豆奖励） */
@Data
@AllArgsConstructor
public class OrderRefundedEvent {
    private String orderNo;
    private Long memberId;
    private int bizType;
    private Long bizId;
    private BigDecimal refundAmount;
    private String reason;
}
