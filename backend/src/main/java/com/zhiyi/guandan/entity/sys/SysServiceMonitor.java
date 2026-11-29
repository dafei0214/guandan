package com.zhiyi.guandan.entity.sys;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_service_monitor")
public class SysServiceMonitor {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String serviceCode;
    private String serviceName;
    private String endpoint;
    private String status;
    private Integer autoRecover;
    private Integer recoverCount;
    private Long responseMs;
    private LocalDateTime lastCheckTime;
    private LocalDateTime lastRecoverTime;
    private String healthDetail;
    private LocalDateTime createTime;
}
