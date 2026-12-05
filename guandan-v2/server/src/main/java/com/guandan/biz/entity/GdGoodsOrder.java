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

/** 商品订单 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_goods_order")
public class GdGoodsOrder extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("订单号") private String orderNo;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("商家ID") private Long merchantId;
    @ExcelProperty("商品ID") private Long goodsId;
    @ExcelProperty("商品名称") private String goodsName;
    @ExcelProperty("数量") private Integer quantity;
    @ExcelProperty("金额") private BigDecimal amount;
    @ExcelProperty("券抵扣") private BigDecimal discountAmount;
    @ExcelProperty("实付金额") private BigDecimal payAmount;
    private String couponIds;
    @ExcelProperty("核销基地ID") private Long baseId;
    @ExcelProperty("备注") private String remark;
    @Dict("gd_pay_status") @ExcelProperty(value = "支付状态", converter = DictConverter.class) private Integer payStatus;
    @Dict("gd_pay_channel") @ExcelProperty(value = "支付渠道", converter = DictConverter.class) private Integer payChannel;
    @ExcelProperty("支付时间") private LocalDateTime payTime;
    @ExcelProperty("支付流水号") private String transactionNo;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("核销码") private String verifyCode;
    @Dict("gd_goods_verify_status") @ExcelProperty(value = "核销状态", converter = DictConverter.class) private Integer verifyStatus;
    @ExcelProperty("核销时间") private LocalDateTime verifyTime;
    @ExcelProperty("核销人") private String verifyBy;
    @ExcelProperty("有效期至") private LocalDateTime expireTime;
    @ExcelProperty("平台抽成") private BigDecimal commissionAmount;
    @ExcelProperty("结算单ID") private Long settleId;
    @ExcelProperty("退款原因") private String refundReason;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("商家") private String merchantName;
    @TableField(exist = false) @ExcelProperty("核销基地") private String baseName;
}
