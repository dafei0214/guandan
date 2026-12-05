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

/** 每日签到 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_sign_in")
public class GdSignIn extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("签到日期") private LocalDate signDate;
    @ExcelProperty("连续天数") private Integer streak;
    @ExcelProperty("获得掼豆") private Integer beans;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
