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

/** 约局信用记录 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_credit_log")
public class GdCreditLog extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("约局ID") private Long matchId;
    @Dict("gd_credit_type") @ExcelProperty(value = "类型", converter = DictConverter.class) private Integer creditType;
    @ExcelProperty("变动分值") private Integer changeScore;
    @ExcelProperty("变动后") private Integer afterScore;
    @ExcelProperty("原因") private String reason;
    @ExcelProperty("记录人ID") private Long reporterId;
    @Dict("gd_credit_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("申诉理由") private String appealReason;
    @ExcelProperty("申诉时间") private LocalDateTime appealTime;
    @ExcelProperty("处理人") private String handleBy;
    @ExcelProperty("处理时间") private LocalDateTime handleTime;
    @ExcelProperty("处理意见") private String handleRemark;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("约局标题") private String matchTitle;
    @TableField(exist = false) private String reporterName;
}
