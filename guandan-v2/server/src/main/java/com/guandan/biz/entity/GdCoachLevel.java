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

/** 陪打收费标准（初级/中级/高级/专业级） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_coach_level")
public class GdCoachLevel extends BaseEntity {
    @Dict("gd_coach_level") @ExcelProperty(value = "等级", converter = DictConverter.class) private Integer level;
    @ExcelProperty("等级名称") private String name;
    @ExcelProperty("每小时价格(元)") private BigDecimal priceHour;
    @ExcelProperty("起订小时") private Integer minHours;
    @ExcelProperty("单次最多小时") private Integer maxHours;
    @ExcelProperty("平台服务费(%)") private BigDecimal commissionRate;
    @ExcelProperty("等级要求") private String requirement;
    @ExcelProperty("服务说明") private String description;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) private Long coachCount;
}
