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

/** 掼豆流水 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_bean_log")
public class GdBeanLog extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("变动掼豆") private Integer changeBeans;
    @ExcelProperty("变动后") private Integer afterBeans;
    @Dict("gd_bean_source") @ExcelProperty(value = "来源", converter = DictConverter.class) private Integer sourceType;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("任务编码") private String taskCode;
    @ExcelProperty("业务ID") private Long bizId;
    @ExcelProperty("说明") private String remark;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
