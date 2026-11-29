package com.guandan.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 服务运行监控项（持久化，用于展示健康状态、自动恢复策略与自愈记录） */
@Data
@TableName("sys_service_monitor")
public class SysServiceMonitor {
    @TableId(type = IdType.AUTO) private Long id;
    /** MYSQL / REDIS / STORAGE / SCHEDULER / DISK / JVM */
    private String serviceCode;
    private String serviceName;
    private String endpoint;
    /** UP 正常 / DEGRADED 降级运行 / DOWN 异常 */
    private String status;
    /** 1 开启自动启动恢复 0 关闭 */
    private Integer autoRecover;
    private Integer failCount;
    private Integer recoverCount;
    private Long responseMs;
    private LocalDateTime lastCheckTime;
    private LocalDateTime lastDownTime;
    private LocalDateTime lastRecoverTime;
    private String healthDetail;
    private Integer sort;
    @TableField(fill = FieldFill.INSERT) private LocalDateTime createTime;
    @TableField(fill = FieldFill.INSERT_UPDATE) private LocalDateTime updateTime;
}
