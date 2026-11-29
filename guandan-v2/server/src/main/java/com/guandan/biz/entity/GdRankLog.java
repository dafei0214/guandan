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

/** 段位变更记录 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_rank_log")
public class GdRankLog extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @Dict("gd_rank_level") @ExcelProperty(value = "原段位", converter = DictConverter.class) private Integer beforeLevel;
    @Dict("gd_rank_level") @ExcelProperty(value = "新段位", converter = DictConverter.class) private Integer afterLevel;
    @ExcelProperty("说明") private String remark;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
