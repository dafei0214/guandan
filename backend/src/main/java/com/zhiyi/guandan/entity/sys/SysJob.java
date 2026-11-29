package com.zhiyi.guandan.entity.sys;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_job")
public class SysJob {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String jobName;
    private String jobGroup;
    private String invokeTarget;
    private String cronExpression;
    private Integer status;
    private LocalDateTime lastRunTime;
    private String lastRunResult;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
