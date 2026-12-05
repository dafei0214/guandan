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

/** 赛事对阵桌（编排与现场计分） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_event_table")
public class GdEventTable extends BaseEntity {
    @ExcelProperty("赛事ID") private Long eventId;
    @ExcelProperty("轮次") private Integer roundNo;
    @ExcelProperty("桌号") private Integer tableNo;
    /** A 方报名ID（个人赛为 2 个，逗号分隔；队伍赛为 1 个） */
    @QueryType(QueryType.Type.IGNORE) private String sideA;
    @QueryType(QueryType.Type.IGNORE) private String sideB;
    @ExcelProperty("A方小分") private Integer scoreA;
    @ExcelProperty("B方小分") private Integer scoreB;
    @ExcelProperty("A方场分") private Integer pointA;
    @ExcelProperty("B方场分") private Integer pointB;
    @ExcelProperty("A方级数") private String levelA;
    @ExcelProperty("B方级数") private String levelB;
    @Dict("gd_table_penalty") private Integer penaltyA;
    @Dict("gd_table_penalty") private Integer penaltyB;
    private BigDecimal adjPointA;
    private BigDecimal adjPointB;
    private Integer adjNetA;
    private Integer adjNetB;
    private Integer locked;
    /** 每副结果 JSON：[{"w":"A","t":1}]，t=1双上6:0 2头游+三游5:1 3头游+末游4:2 */
    @QueryType(QueryType.Type.IGNORE) private String deals;
    @Dict("gd_table_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    private Long submitMemberId;
    private String submitSide;
    @ExcelProperty("录分时间") private LocalDateTime submitTime;
    private Long confirmMemberId;
    @ExcelProperty("确认时间") private LocalDateTime confirmTime;
    @ExcelProperty("备注") private String remark;
    @TableField(exist = false) @ExcelProperty("A方") private String namesA;
    @TableField(exist = false) @ExcelProperty("B方") private String namesB;
    @TableField(exist = false) private String submitName;
    @TableField(exist = false) private String confirmName;
    @TableField(exist = false) private String mySide;
}
