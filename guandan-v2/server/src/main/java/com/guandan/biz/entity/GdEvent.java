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

/** 赛事 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_event")
public class GdEvent extends BaseEntity {
    @ExcelProperty("赛事名称") private String name;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @Dict("gd_event_type") @ExcelProperty(value = "赛事类型", converter = DictConverter.class) private Integer eventType;
    @ExcelProperty("基地ID") private Long baseId;
    @ExcelProperty("开始时间") private LocalDateTime startTime;
    @ExcelProperty("结束时间") private LocalDateTime endTime;
    @ExcelProperty("报名截止") private LocalDateTime signupEndTime;
    @ExcelProperty("人数上限") private Integer maxPlayers;
    @ExcelProperty("已报名") private Integer signupCount;
    @ExcelProperty("冠军积分") private Integer championPoints;
    @ExcelProperty("赛事规则") private String rules;
    @ExcelProperty("赛事介绍") private String intro;
    @Dict("gd_event_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
    @TableField(exist = false) private Boolean signed;
}
