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

/** 日常记分 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_score_game")
public class GdScoreGame extends BaseEntity {
    @ExcelProperty("创建人ID") private Long memberId;
    @ExcelProperty("标题") private String title;
    @ExcelProperty("A队") private String teamA;
    @ExcelProperty("B队") private String teamB;
    @ExcelProperty("玩家") private String players;
    @ExcelProperty("A队级") private Integer levelA;
    @ExcelProperty("B队级") private Integer levelB;
    @ExcelProperty("当前打几") private Integer playLevel;
    @ExcelProperty("局数") private Integer roundCount;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("获胜方") private String winner;
    @ExcelProperty("关联约局ID") private Long matchId;
    @Dict("gd_score_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("创建人") private String memberName;
}
