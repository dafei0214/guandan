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

/** 赛事成绩积分 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_event_score")
public class GdEventScore extends BaseEntity {
    @ExcelProperty("赛事ID") private Long eventId;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("名次") private Integer ranking;
    @ExcelProperty("获得积分") private Integer points;
    @ExcelProperty("备注") private String remark;
    @TableField(exist = false) @ExcelProperty("赛事名称") private String eventName;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
