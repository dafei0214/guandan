package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_payment_order")
public class GdPaymentOrder extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("订单号") private String orderNo;
    @Dict("gd_pay_biz_type") @ExcelProperty(value = "业务类型", converter = DictConverter.class) private Integer bizType;
    @ExcelProperty("关联业务ID") private Long bizId;
    @ExcelProperty("业务标题") private String bizTitle;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("应付服务费(元)") private BigDecimal feeAmount;
    @ExcelProperty("优惠抵扣(元)") private BigDecimal discountAmount;
    @ExcelProperty("实付金额(元)") private BigDecimal payAmount;
    @ExcelProperty("使用券ID") private String couponIds;
    @Dict("gd_order_pay_status") @ExcelProperty(value = "支付状态", converter = DictConverter.class) private Integer payStatus;
    @Dict("gd_pay_channel") @ExcelProperty(value = "支付方式", converter = DictConverter.class) private Integer payChannel;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("交易流水号") private String transactionId;
    @ExcelProperty("支付时间") private LocalDateTime payTime;
    @ExcelProperty("退款说明") private String refundReason;
    @ExcelProperty("退款时间") private LocalDateTime refundTime;
    @ExcelProperty("超时时间") private LocalDateTime expireTime;
    @ExcelProperty("备注") private String remark;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
