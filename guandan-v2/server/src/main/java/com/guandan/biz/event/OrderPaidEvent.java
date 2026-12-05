package com.guandan.biz.event;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.math.BigDecimal;

/** 统一订单支付成功事件（由 PaymentCenterService 发布，推广引擎等订阅） */
@Data
@AllArgsConstructor
public class OrderPaidEvent {
    private String orderNo;
    private Long memberId;
    /** 1赛事报名 2商家商品 3会员开卡 4陪打预约 5供应商城 6牌桌台费 7储值充值 */
    private int bizType;
    private Long bizId;
    private String bizTitle;
    private BigDecimal payAmount;
    /** 1模拟支付 2微信支付/后台 3线下收款 4余额支付 */
    private int payChannel;
    /** 是否线下手工收款 */
    private boolean offline;
    /** 是否计入推广奖励（储值充值本身为 false，消费余额时为 true） */
    private boolean eligibleForPromo;
}
