package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.*;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 认证课程 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_course")
public class GdCourse extends BaseEntity {
    @ExcelProperty("课程名称") private String name;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @Dict("gd_course_type") @ExcelProperty(value = "课程类型", converter = DictConverter.class) private Integer courseType;
    @ExcelProperty("讲师") private String teacher;
    @ExcelProperty("讲师IP档案ID") private Long instructorId;
    @ExcelProperty("基地ID") private Long baseId;
    @ExcelProperty("开课时间") private LocalDateTime startTime;
    @ExcelProperty("课时") private Integer hours;
    @ExcelProperty("名额") private Integer capacity;
    @ExcelProperty("已报名") private Integer signupCount;
    @ExcelProperty("认证证书") private String certificate;
    @ExcelProperty("课程介绍") private String intro;
    @Dict("gd_course_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
    @TableField(exist = false) private Boolean signed;
}
