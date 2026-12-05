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

/** 储值余额流水 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_balance_log")
public class GdBalanceLog extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("变动金额") private BigDecimal changeAmount;
    @ExcelProperty("变动后余额") private BigDecimal afterAmount;
    @Dict("gd_balance_type") @ExcelProperty(value = "类型", converter = DictConverter.class) private Integer bizType;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("业务单号") private String bizNo;
    @ExcelProperty("说明") private String remark;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
