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

/** 课程报名 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_course_signup")
public class GdCourseSignup extends BaseEntity {
    @ExcelProperty("课程ID") private Long courseId;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("联系电话") private String phone;
    @Dict("gd_course_signup_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("课程名称") private String courseName;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
