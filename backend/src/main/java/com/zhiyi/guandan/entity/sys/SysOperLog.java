package com.zhiyi.guandan.entity.sys;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_oper_log")
public class SysOperLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String module;
    private String businessType;
    private String operName;
    private String requestMethod;
    private String requestUrl;
    private String ipAddr;
    private String requestParams;
    private String summary;
    private Long costMs;
    private Integer status;
    private String errorMsg;
    private LocalDateTime createTime;
}
