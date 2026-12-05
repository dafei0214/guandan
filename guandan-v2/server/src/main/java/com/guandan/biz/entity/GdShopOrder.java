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
import java.time.LocalDateTime;
import java.util.List;

/** 供应商城：订单 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_shop_order")
public class GdShopOrder extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("订单号") private String orderNo;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("商品金额") private BigDecimal goodsAmount;
    @ExcelProperty("运费") private BigDecimal freight;
    @ExcelProperty("实付金额") private BigDecimal payAmount;
    @ExcelProperty("件数") private Integer itemCount;
    @ExcelProperty("商品摘要") private String goodsSummary;
    @ExcelProperty("收货人") private String receiver;
    @ExcelProperty("收货电话") private String receiverPhone;
    @ExcelProperty("收货地址") private String receiverAddress;
    @ExcelProperty("买家留言") private String remark;
    @Dict("gd_shop_order_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @Dict("gd_pay_channel") @ExcelProperty(value = "支付方式", converter = DictConverter.class) private Integer payChannel;
    @ExcelProperty("支付时间") private LocalDateTime payTime;
    @ExcelProperty("交易流水") private String transactionNo;
    @ExcelProperty("快递公司") private String expressCompany;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("快递单号") private String expressNo;
    @ExcelProperty("发货时间") private LocalDateTime shipTime;
    @ExcelProperty("收货时间") private LocalDateTime receiveTime;
    @ExcelProperty("取消/退款原因") private String cancelReason;
    @ExcelProperty("退款时间") private LocalDateTime refundTime;
    @TableField(exist = false) @ExcelProperty("会员") private String memberName;
    @TableField(exist = false) private List<GdShopOrderItem> items;
    @TableField(exist = false) private List<GdShopLogistics> logistics;
}
