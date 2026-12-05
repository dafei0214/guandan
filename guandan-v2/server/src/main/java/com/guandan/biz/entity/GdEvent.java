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
    /** 1 个人赛（每桌 4 人，系统配搭档）2 队伍赛（每个报名为一队，每桌 2 队） */
    @Dict("gd_play_mode") @ExcelProperty(value = "参赛形式", converter = DictConverter.class) private Integer playMode;
    /** 1 积分编排赛（首轮随机，之后按总分排桌、避免重复相遇） 2 随机团团转（每轮随机） */
    @Dict("gd_event_format") @ExcelProperty(value = "赛制", converter = DictConverter.class) private Integer format;
    @ExcelProperty("总轮数") private Integer totalRounds;
    @ExcelProperty("当前轮次") private Integer currentRound;
    @ExcelProperty("赛事规则") private String rules;
    @ExcelProperty("赛事介绍") private String intro;
    @Dict("gd_event_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
    @TableField(exist = false) private Boolean signed;
}
