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

/** 陪打师 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_coach")
public class GdCoach extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("展示名") private String name;
    @QueryType(QueryType.Type.IGNORE) private String avatar;
    @QueryType(QueryType.Type.IGNORE) private String photos;
    @Dict("sys_user_gender") @ExcelProperty(value = "性别", converter = DictConverter.class) private Integer gender;
    @ExcelProperty("掼蛋年限") private Integer playYears;
    @ExcelProperty("城市") private String city;
    @ExcelProperty("陪打区域") private String areas;
    @ExcelProperty("个人简介") private String intro;
    @ExcelProperty("擅长标签") private String skills;
    @ExcelProperty("牌技") private Integer abilitySkill;
    @ExcelProperty("配合") private Integer abilityCoop;
    @ExcelProperty("讲解") private Integer abilityTeach;
    @ExcelProperty("心态") private Integer abilityMind;
    @ExcelProperty("才艺") private String talents;
    @ExcelProperty("战绩荣誉") private String honors;
    @ExcelProperty("可约星期") private String weekdays;
    @ExcelProperty("可约开始") private String timeStart;
    @ExcelProperty("可约结束") private String timeEnd;
    @Dict("gd_coach_level") @ExcelProperty(value = "等级", converter = DictConverter.class) private Integer level;
    @ExcelProperty("申请等级") private Integer applyLevel;
    @Dict("gd_coach_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("审核意见") private String auditRemark;
    @ExcelProperty("审核时间") private LocalDateTime auditTime;
    @ExcelProperty("评分") private BigDecimal rating;
    @ExcelProperty("评价数") private Integer ratingCount;
    @ExcelProperty("完成单数") private Integer orderCount;
    @ExcelProperty("推荐") private Integer recommend;
    @ExcelProperty("排序") private Integer sort;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) private BigDecimal priceHour;
    @TableField(exist = false) private String levelName;
    @TableField(exist = false) private Integer minHours;
}
