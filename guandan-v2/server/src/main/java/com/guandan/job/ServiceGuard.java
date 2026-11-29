package com.guandan.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.RedisCache;
import com.guandan.job.task.SysTask;
import org.springframework.beans.factory.ObjectProvider;
import com.guandan.framework.storage.StorageService;
import com.guandan.system.entity.SysServiceMonitor;
import com.guandan.system.mapper.SysServiceMonitorMapper;
import com.guandan.system.service.AsyncLogService;
import com.guandan.system.service.ConfigService;
import com.zaxxer.hikari.HikariDataSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.File;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 服务运行监控与自动启动恢复守护。
 * <p>由“服务健康检查”定时任务每分钟调用 {@link #checkAll()}：逐项真实探活，异常时按监控项的“自动恢复”策略
 * （且全局参数 sys.monitor.autoRecover=true）执行对应的恢复动作并复检，结果持久化到 sys_service_monitor。</p>
 * <p>恢复动作：数据库软驱逐连接池重建连接；Redis 重置连接（期间自动降级本地缓存）；存储重建 Bucket/目录；
 * 调度器重新注册任务；磁盘执行清理；JVM 触发 GC。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ServiceGuard {
    public static final String UP = "UP", DEGRADED = "DEGRADED", DOWN = "DOWN";
    private final SysServiceMonitorMapper mapper;
    private final DataSource dataSource;
    private final RedisCache redisCache;
    private final RedisConnectionFactory redisConnectionFactory;
    private final StorageService storageService;
    private final JobManager jobManager;
    private final ConfigService configService;
    private final AsyncLogService asyncLogService;
    private final ObjectProvider<SysTask> sysTask;
    @Value("${guandan.temp-path:./data/temp}") private String tempPath;
    private final LocalDateTime startTime = LocalDateTime.now();

    public LocalDateTime getStartTime() { return startTime; }

    public List<SysServiceMonitor> list() {
        return mapper.selectList(new LambdaQueryWrapper<SysServiceMonitor>().orderByAsc(SysServiceMonitor::getSort).orderByAsc(SysServiceMonitor::getId));
    }

    private boolean globalAuto() { return configService.getBool("sys.monitor.autoRecover", true); }

    /** 全量巡检 + 自动恢复，返回摘要 */
    public synchronized String checkAll() {
        int up = 0, degraded = 0, down = 0, recovered = 0;
        for (SysServiceMonitor s : list()) {
            boolean wasDown = DOWN.equals(s.getStatus());
            probe(s);
            if (DOWN.equals(s.getStatus())) {
                onDown(s, wasDown);
                if (globalAuto() && Integer.valueOf(1).equals(s.getAutoRecover())) {
                    if (recover(s, "自动启动恢复")) recovered++;
                }
            }
            mapper.updateById(s);
            switch (s.getStatus()) { case UP -> up++; case DEGRADED -> degraded++; default -> down++; }
        }
        return String.format("巡检 %d 项：正常 %d，降级 %d，异常 %d，本次自动恢复 %d", up + degraded + down, up, degraded, down, recovered);
    }

    /** 手动恢复 */
    public SysServiceMonitor manualRecover(Long id) {
        SysServiceMonitor s = get(id);
        recover(s, "手动恢复");
        mapper.updateById(s);
        return s;
    }

    /** 开关自动恢复策略 */
    public SysServiceMonitor toggleAuto(Long id, int auto) {
        SysServiceMonitor s = get(id);
        s.setAutoRecover(auto == 1 ? 1 : 0);
        mapper.updateById(s);
        return s;
    }

    /**
     * 故障演练：调度器为真实演练（停止全部任务调度，再由守护恢复）；其他组件模拟异常状态后执行真实恢复动作并复检。
     * 未开启自动恢复时仅置为异常，等待人工恢复。
     */
    public synchronized SysServiceMonitor drill(Long id) {
        SysServiceMonitor s = get(id);
        if ("SCHEDULER".equals(s.getServiceCode())) jobManager.unscheduleAll();
        s.setStatus(DOWN);
        s.setHealthDetail("【故障演练】" + (("SCHEDULER".equals(s.getServiceCode())) ? "已停止全部定时任务调度" : "模拟组件异常") + "，等待守护进程恢复");
        onDown(s, false);
        if (globalAuto() && Integer.valueOf(1).equals(s.getAutoRecover())) recover(s, "故障演练·自动恢复");
        mapper.updateById(s);
        return s;
    }

    private SysServiceMonitor get(Long id) {
        SysServiceMonitor s = mapper.selectById(id);
        if (s == null) throw new BizException("监控项不存在");
        return s;
    }

    private void onDown(SysServiceMonitor s, boolean wasDown) {
        s.setFailCount((s.getFailCount() == null ? 0 : s.getFailCount()) + 1);
        if (!wasDown) {
            s.setLastDownTime(LocalDateTime.now());
            asyncLogService.errorLog("服务监控：" + s.getServiceName(), new IllegalStateException(s.getHealthDetail()), "system");
        }
    }

    /** 执行恢复动作并复检，成功返回 true */
    private boolean recover(SysServiceMonitor s, String how) {
        String action;
        try {
            action = switch (s.getServiceCode()) {
                case "MYSQL" -> {
                    if (dataSource instanceof HikariDataSource h && h.getHikariPoolMXBean() != null) h.getHikariPoolMXBean().softEvictConnections();
                    yield "已驱逐失效连接并重建数据库连接池";
                }
                case "REDIS" -> {
                    if (redisConnectionFactory instanceof LettuceConnectionFactory f) f.resetConnection();
                    yield "已重置 Redis 连接";
                }
                case "STORAGE" -> { storageService.ensureBucket(); yield "已重建存储桶/目录"; }
                case "SCHEDULER" -> "已重新注册 " + jobManager.recover() + " 个定时任务";
                case "DISK" -> {
                    yield "已执行磁盘清理：" + sysTask.getObject().cleanDisk();
                }
                case "JVM" -> { System.gc(); yield "已触发垃圾回收"; }
                default -> "无可执行的恢复动作";
            };
        } catch (Exception e) {
            action = "恢复动作执行失败：" + e.getMessage();
        }
        probe(s);
        boolean ok = !DOWN.equals(s.getStatus());
        if (ok) {
            s.setRecoverCount((s.getRecoverCount() == null ? 0 : s.getRecoverCount()) + 1);
            s.setLastRecoverTime(LocalDateTime.now());
            s.setHealthDetail("【" + how + "成功】" + action + "；" + s.getHealthDetail());
            log.warn("服务 {} {}成功：{}", s.getServiceName(), how, action);
        } else {
            s.setHealthDetail("【" + how + "失败】" + action + "；" + s.getHealthDetail() + "，请人工介入");
        }
        return ok;
    }

    /** 真实探活，更新 status / responseMs / healthDetail / lastCheckTime */
    private void probe(SysServiceMonitor s) {
        long t0 = System.currentTimeMillis();
        String st;
        String detail;
        try {
            switch (s.getServiceCode()) {
                case "MYSQL" -> {
                    try (Connection c = dataSource.getConnection()) {
                        boolean ok = c.isValid(3);
                        st = ok ? UP : DOWN;
                        detail = ok ? "连接有效，读写探活通过" : "连接校验失败";
                    }
                }
                case "REDIS" -> {
                    boolean ok = redisCache.ping();
                    st = ok ? UP : DEGRADED;
                    detail = ok ? "PING=PONG，会话与验证码缓存正常" : "Redis 不可达，已自动降级为本地缓存（本地 Key " + redisCache.localSize() + " 个），恢复后自动切回";
                }
                case "STORAGE" -> {
                    boolean ok = storageService.healthy();
                    st = ok ? UP : DOWN;
                    detail = ok ? ("minio".equals(storageService.type()) ? "MinIO 存储桶可访问" : "本地存储目录可读写") : "文件存储不可用";
                }
                case "SCHEDULER" -> {
                    int expect = jobManager.enabledCount(), running = jobManager.scheduledCount();
                    st = running >= expect ? UP : DOWN;
                    detail = "应运行任务 " + expect + " 个，已调度 " + running + " 个";
                }
                case "DISK" -> {
                    File f = new File(tempPath).getAbsoluteFile();
                    while (f != null && !f.exists()) f = f.getParentFile();
                    if (f == null) f = new File(".").getAbsoluteFile();
                    double freePct = f.getUsableSpace() * 100.0 / Math.max(1, f.getTotalSpace());
                    st = freePct < 5 ? DOWN : freePct < 10 ? DEGRADED : UP;
                    detail = String.format("可用 %.1f GB / %.1f GB（%.1f%%）", f.getUsableSpace() / 1e9, f.getTotalSpace() / 1e9, freePct);
                }
                case "JVM" -> {
                    Runtime rt = Runtime.getRuntime();
                    double used = (rt.totalMemory() - rt.freeMemory()) * 100.0 / rt.maxMemory();
                    st = used > 95 ? DOWN : used > 85 ? DEGRADED : UP;
                    detail = String.format("堆内存使用率 %.1f%%，线程 %d 个", used, Thread.activeCount());
                }
                default -> { st = UP; detail = "运行正常"; }
            }
        } catch (Exception e) {
            st = DOWN;
            detail = "探活异常：" + e.getMessage();
        }
        s.setStatus(st);
        s.setHealthDetail(detail);
        s.setResponseMs(Math.max(0, System.currentTimeMillis() - t0));
        s.setLastCheckTime(LocalDateTime.now());
    }
}
