package com.zhiyi.guandan.entity.sys;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_error_log")
public class SysErrorLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String module;
    private String requestUrl;
    private String requestMethod;
    private String exceptionType;
    private String errorSummary;
    private String stackTrace;
    private String operName;
    private String ipAddr;
    private String severity;
    private Integer resolved;
    private LocalDateTime createTime;
}
