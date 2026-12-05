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

/** 拼团团队 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_group_team")
public class GdGroupTeam extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("团号") private String teamNo;
    @ExcelProperty("活动ID") private Long activityId;
    @ExcelProperty("团长ID") private Long leaderId;
    @ExcelProperty("成团人数") private Integer groupSize;
    @ExcelProperty("已参团") private Integer joinedCount;
    @Dict("gd_group_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("截止时间") private LocalDateTime expireTime;
    @ExcelProperty("成团时间") private LocalDateTime successTime;
    @TableField(exist = false) @ExcelProperty("活动名称") private String activityName;
    @TableField(exist = false) @ExcelProperty("团长") private String leaderName;
    @TableField(exist = false) private java.util.List<java.util.Map<String, Object>> members;
}
