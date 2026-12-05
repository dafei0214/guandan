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

/** 商家结算单 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_settlement")
public class GdSettlement extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("结算单号") private String settleNo;
    @ExcelProperty("商家ID") private Long merchantId;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("结算月份") private String period;
    @ExcelProperty("订单数") private Integer orderCount;
    @ExcelProperty("核销总额") private BigDecimal grossAmount;
    @ExcelProperty("平台抽成") private BigDecimal commissionAmount;
    @ExcelProperty("应结金额") private BigDecimal netAmount;
    @Dict("gd_settle_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("打款时间") private LocalDateTime payTime;
    @ExcelProperty("打款备注") private String payRemark;
    @TableField(exist = false) @ExcelProperty("商家") private String merchantName;
    @TableField(exist = false) @ExcelProperty("结算账户") private String settleAccount;
}
