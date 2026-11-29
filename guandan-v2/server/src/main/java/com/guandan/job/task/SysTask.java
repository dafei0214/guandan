package com.guandan.job.task;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.utils.RedisCache;
import com.guandan.framework.storage.StorageService;
import com.guandan.job.HealthMonitor;
import com.guandan.job.JobManager;
import com.guandan.system.entity.*;
import com.guandan.system.mapper.*;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;

/** 系统任务：磁盘清理、日志清理、服务健康检查与自动恢复 */
@Slf4j
@Component("sysTask")
@RequiredArgsConstructor
public class SysTask {
    private final ConfigService configService;
    private final SysLoginLogMapper loginLogMapper;
    private final SysOperLogMapper operLogMapper;
    private final SysJobLogMapper jobLogMapper;
    private final SysErrorLogMapper errorLogMapper;
    private final JdbcTemplate jdbcTemplate;
    private final RedisCache redisCache;
    private final StorageService storageService;
    private final HealthMonitor healthMonitor;
    private final JobManager jobManager;
    @Value("${guandan.temp-path:./data/temp}") private String tempPath;
    @Value("${guandan.log-path:./logs}") private String logPath;

    /** 定时清理磁盘：临时目录过期文件 + 过期应用日志文件 */
    public String cleanDisk() {
        long tempDays = configService.getLong("sys.disk.tempKeepDays", 3);
        long logDays = configService.getLong("sys.disk.logKeepDays", 30);
        long[] a = clean(Paths.get(tempPath), tempDays, null);
        long[] b = clean(Paths.get(logPath), logDays, ".log");
        File root = new File(".").getAbsoluteFile();
        long freeGb = root.getUsableSpace() / 1024 / 1024 / 1024;
        return String.format("清理临时文件 %d 个(%.2fMB)，过期日志文件 %d 个(%.2fMB)，磁盘剩余 %dGB",
                a[0], a[1] / 1048576.0, b[0], b[1] / 1048576.0, freeGb);
    }

    /** 清理数据库中的过期日志 */
    public String cleanLogs() {
        long days = configService.getLong("sys.log.keepDays", 180);
        LocalDateTime t = LocalDateTime.now().minusDays(days);
        int n1 = loginLogMapper.delete(new LambdaQueryWrapper<SysLoginLog>().lt(SysLoginLog::getCreateTime, t));
        int n2 = operLogMapper.delete(new LambdaQueryWrapper<SysOperLog>().lt(SysOperLog::getCreateTime, t));
        int n3 = jobLogMapper.delete(new LambdaQueryWrapper<SysJobLog>().lt(SysJobLog::getCreateTime, LocalDateTime.now().minusDays(30)));
        int n4 = errorLogMapper.delete(new LambdaQueryWrapper<SysErrorLog>().lt(SysErrorLog::getCreateTime, t).eq(SysErrorLog::getHandled, 1));
        return String.format("清理 %d 天前日志：登录 %d 条，操作 %d 条，任务 %d 条，已处理异常 %d 条", days, n1, n2, n3, n4);
    }

    /** 服务运行监控：检查数据库/Redis/文件存储/调度器，异常时自动恢复 */
    public String healthCheck() {
        StringBuilder sb = new StringBuilder();
        try { jdbcTemplate.queryForObject("select 1", Integer.class); healthMonitor.report("MySQL 数据库", true, "连接正常"); sb.append("MySQL正常；"); }
        catch (Exception e) { healthMonitor.report("MySQL 数据库", false, e.getMessage()); sb.append("MySQL异常；"); }
        boolean redisUp = redisCache.ping();
        healthMonitor.report("Redis 缓存", redisUp, redisUp ? "连接正常" : "无法连接，连接池将自动重连");
        sb.append(redisUp ? "Redis正常；" : "Redis异常；");
        String stName = "文件存储(" + storageService.type() + ")";
        boolean st = storageService.healthy();
        if (!st) {
            try { storageService.ensureBucket(); st = storageService.healthy(); if (st) healthMonitor.recovered(stName); }
            catch (Exception ignored) { }
        }
        healthMonitor.report(stName, st, st ? "读写正常" : "不可用，已尝试自动恢复");
        sb.append(st ? "存储正常；" : "存储异常；");
        int recovered = jobManager.recover();
        healthMonitor.report("定时调度器", true, recovered > 0 ? "自动恢复 " + recovered + " 个任务" : "运行中任务 " + jobManager.scheduledCount() + " 个");
        if (recovered > 0) healthMonitor.recovered("定时调度器");
        sb.append("调度器正常").append(recovered > 0 ? "，恢复任务" + recovered + "个" : "");
        Runtime rt = Runtime.getRuntime();
        double used = (rt.totalMemory() - rt.freeMemory()) * 100.0 / rt.maxMemory();
        boolean memOk = used < 90;
        if (!memOk) System.gc();
        healthMonitor.report("JVM 内存", memOk, String.format("使用率 %.1f%%", used));
        return sb.toString();
    }

    private long[] clean(Path dir, long days, String suffix) {
        long[] r = {0, 0};
        if (!Files.exists(dir)) return r;
        long expire = System.currentTimeMillis() - days * 86400_000L;
        try {
            Files.walkFileTree(dir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path f, BasicFileAttributes attrs) throws IOException {
                    String n = f.getFileName().toString();
                    if (n.equals("guandan.log")) return FileVisitResult.CONTINUE;
                    if (suffix != null && !n.endsWith(suffix)) return FileVisitResult.CONTINUE;
                    if (attrs.lastModifiedTime().toMillis() < expire) {
                        r[0]++; r[1] += attrs.size();
                        Files.deleteIfExists(f);
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (Exception e) { log.warn("清理目录失败 {}", dir); }
        return r;
    }
}
