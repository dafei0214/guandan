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
@TableName("gd_merchant_order")
public class GdMerchantOrder extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("订单号") private String orderNo;
    @ExcelProperty("商品ID") private Long itemId;
    @ExcelProperty("商品名称") private String itemName;
    @ExcelProperty("核销基地ID") private Long baseId;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("份数") private Integer quantity;
    @ExcelProperty("实付金额(元)") private BigDecimal payAmount;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("核销码") private String verifyCode;
    @Dict("gd_merchant_order_status") @ExcelProperty(value = "订单状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("核销时间") private LocalDateTime verifyTime;
    @ExcelProperty("核销人") private String verifyBy;
    @ExcelProperty("截止时间") private LocalDateTime expireTime;
    @ExcelProperty("备注") private String remark;
    @TableField(exist = false) @ExcelProperty("核销基地") private String baseName;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
