package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @EqualsAndHashCode(callSuper = true) @ExcelIgnoreUnannotated
@TableName("gd_daily_reconcile")
public class GdDailyReconcile extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("对账日期") private String bizDate;
    @ExcelProperty("订单笔数") private Integer orderCount;
    @ExcelProperty("业务应收") private BigDecimal orderGrossAmount;
    @ExcelProperty("支付实收") private BigDecimal payNetAmount;
    @ExcelProperty("钱包/银票扣款") private BigDecimal walletPayAmount;
    @ExcelProperty("当日退款") private BigDecimal refundAmount;
    @ExcelProperty("四向分账合计") private BigDecimal splitTotalAmount;
    @ExcelProperty("期末预收款") private BigDecimal prepaidBalance;
    @ExcelProperty("差异额") private BigDecimal diffAmount;
    @ExcelProperty("差异率(%)") private BigDecimal diffRatePct;
    @QueryType(QueryType.Type.EQ) @Dict("gd_reconcile_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("告警说明") private String alertMsg;
    @ExcelProperty("核销人") private String checkedBy;
    @ExcelProperty("核销时间") private LocalDateTime checkedTime;
}
