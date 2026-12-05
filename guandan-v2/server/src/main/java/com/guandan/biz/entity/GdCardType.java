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

/** 会员卡类型 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_card_type")
public class GdCardType extends BaseEntity {
    @ExcelProperty("卡名称") private String name;
    @ExcelProperty("售价(元)") private BigDecimal price;
    @ExcelProperty("免费次数") private Integer freeTimes;
    @ExcelProperty("有效天数") private Integer validDays;
    /** 1=有效期内不限次到场训练（自带茶，BP 211月卡/985年卡口径） */
    @Dict("sys_yes_no") @ExcelProperty("不限次卡") private Integer unlimitedFlag;
    @ExcelProperty("权益说明") private String description;
    @ExcelProperty("卡面颜色") private String color;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
}
