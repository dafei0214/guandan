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

/** 记分明细 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_score_round")
public class GdScoreRound extends BaseEntity {
    @ExcelProperty("记分ID") private Long gameId;
    @ExcelProperty("第几局") private Integer roundNo;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("头游方") private String winSide;
    @Dict("gd_score_result") @ExcelProperty(value = "结果", converter = DictConverter.class) private Integer result;
    @ExcelProperty("打几") private Integer playLevel;
    @ExcelProperty("A队级") private Integer levelA;
    @ExcelProperty("B队级") private Integer levelB;
    @ExcelProperty("说明") private String note;
}
