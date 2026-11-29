package com.guandan.system.entity;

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
import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("sys_job")
public class SysJob extends BaseEntity {
    @ExcelProperty("任务名称") private String jobName;
    @Dict("sys_job_group") @ExcelProperty(value = "任务分组", converter = DictConverter.class) private Integer jobGroup;
    @ExcelProperty("调用目标") private String invokeTarget;
    @ExcelProperty("Cron表达式") private String cronExpression;
    /** 0允许并发 1禁止 */
    @Dict("sys_yes_no") @ExcelProperty(value = "允许并发", converter = DictConverter.class) private Integer concurrent;
    /** 0运行中 1已停止 */
    @Dict("sys_job_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("备注") private String remark;
    @TableField(exist = false) private LocalDateTime nextFireTime;
}
