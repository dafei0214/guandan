package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 论坛版主治理审计与举报日志 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_forum_mod_log")
public class GdForumModLog extends BaseEntity {
    private Long zoneId;
    private Long operatorId;
    @ExcelProperty("来源") private String operatorType; // mod / admin / user
    @ExcelProperty("动作") private String action;
    @ExcelProperty("对象类型") private String targetType;
    @ExcelProperty("对象ID") private Long targetId;
    @ExcelProperty("原因说明") private String reason;
    @TableField(exist = false) @ExcelProperty("专区") private String zoneName;
    @TableField(exist = false) @ExcelProperty("操作人") private String operatorName;
}
