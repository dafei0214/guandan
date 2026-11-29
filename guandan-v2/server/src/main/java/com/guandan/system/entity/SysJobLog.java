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
@TableName("sys_job_log")
public class SysJobLog extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("任务ID") private Long jobId;
    @ExcelProperty("任务名称") private String jobName;
    @ExcelProperty("调用目标") private String invokeTarget;
    @ExcelProperty("触发方式") private String triggerType;
    @Dict("sys_common_status") @ExcelProperty(value = "执行状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("日志信息") private String message;
    @ExcelProperty("异常信息") private String exceptionInfo;
    @ExcelProperty("开始时间") private LocalDateTime startTime;
    @ExcelProperty("结束时间") private LocalDateTime endTime;
    @ExcelProperty("耗时(毫秒)") private Long costTime;
}
