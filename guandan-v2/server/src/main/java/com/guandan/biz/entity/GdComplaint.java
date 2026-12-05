package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data @EqualsAndHashCode(callSuper = true) @ExcelIgnoreUnannotated
@TableName("gd_complaint")
public class GdComplaint extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("工单号") private String ticketNo;
    @QueryType(QueryType.Type.EQ) private Integer ticketType;
    @QueryType(QueryType.Type.EQ) private Long memberId;
    private String targetType;
    private Long targetId;
    @ExcelProperty("标题") private String title;
    @ExcelProperty("详细说明") private String content;
    private String evidenceImages;
    @ExcelProperty("24h响应截止") private LocalDateTime slaDeadline;
    @ExcelProperty("首次响应时间") private LocalDateTime firstReplyTime;
    @ExcelProperty("响应人") private String firstReplyBy;
    private String firstReplyNote;
    @ExcelProperty("裁定结果") private String rulingAction;
    @ExcelProperty("裁定说明") private String rulingNote;
    @ExcelProperty("裁定人") private String rulingBy;
    @ExcelProperty("裁定时间") private LocalDateTime rulingTime;
    private Integer memberConfirmed;
    @QueryType(QueryType.Type.EQ) @Dict("gd_complaint_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;

    @TableField(exist = false) @ExcelProperty("提交会员") private String memberName;
    @TableField(exist = false) private Boolean slaOverdue;
}
