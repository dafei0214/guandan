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

/** 积分流水 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_point_log")
public class GdPointLog extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("变动积分") private Integer changePoints;
    @ExcelProperty("变动后积分") private Integer afterPoints;
    @Dict("gd_point_source") @ExcelProperty(value = "来源", converter = DictConverter.class) private Integer sourceType;
    private Long bizId;
    @ExcelProperty("说明") private String remark;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
