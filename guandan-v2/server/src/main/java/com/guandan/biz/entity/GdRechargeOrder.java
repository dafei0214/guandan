package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.*;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 储值充值订单 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_recharge_order")
public class GdRechargeOrder extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("订单号") private String orderNo;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("套餐ID") private Long planId;
    @ExcelProperty("套餐名称") private String planName;
    @ExcelProperty("充值金额") private BigDecimal payAmount;
    @ExcelProperty("赠送金额") private BigDecimal giftAmount;
    @Dict("gd_pay_status") @ExcelProperty(value = "支付状态", converter = DictConverter.class) private Integer payStatus;
    @Dict("gd_pay_channel") @ExcelProperty(value = "支付渠道", converter = DictConverter.class) private Integer payChannel;
    @ExcelProperty("支付时间") private LocalDateTime payTime;
    @ExcelProperty("支付流水号") private String transactionNo;
    @ExcelProperty("退款金额") private BigDecimal refundAmount;
    @ExcelProperty("退款时间") private LocalDateTime refundTime;
    @ExcelProperty("退款原因") private String refundReason;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
