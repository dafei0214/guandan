package com.guandan.system.controller;

import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.utils.RedisCache;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.TokenService;
import com.guandan.job.ServiceGuard;
import com.guandan.system.entity.SysServiceMonitor;
import com.guandan.job.task.SysTask;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import oshi.SystemInfo;
import oshi.hardware.CentralProcessor;
import oshi.hardware.GlobalMemory;
import oshi.software.os.OSFileStore;
import oshi.software.os.OperatingSystem;

import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/** 服务监控：服务器/JVM/磁盘/组件健康/在线用户 */
@RestController
@RequestMapping("/api/admin/monitor")
@RequiredArgsConstructor
public class MonitorController {
    private static final SystemInfo SI = new SystemInfo();
    private final ServiceGuard serviceGuard;
    private final SysTask sysTask;
    private final RedisCache redisCache;
    private final TokenService tokenService;

    @GetMapping("/server")
    @Perm("monitor:server:list")
    public R<Map<String, Object>> server() throws Exception {
        Map<String, Object> r = new LinkedHashMap<>();
        CentralProcessor cpu = SI.getHardware().getProcessor();
        long[] prev = cpu.getSystemCpuLoadTicks();
        Thread.sleep(300);
        double load = cpu.getSystemCpuLoadBetweenTicks(prev) * 100;
        r.put("cpu", Map.of("cores", cpu.getLogicalProcessorCount(), "used", round(load), "model", cpu.getProcessorIdentifier().getName().trim()));
        GlobalMemory mem = SI.getHardware().getMemory();
        long total = mem.getTotal(), avail = mem.getAvailable();
        r.put("mem", Map.of("total", gb(total), "used", gb(total - avail), "free", gb(avail), "usage", round((total - avail) * 100.0 / total)));
        Runtime rt = Runtime.getRuntime();
        long jt = rt.totalMemory(), jf = rt.freeMemory(), jm = rt.maxMemory();
        var rb = ManagementFactory.getRuntimeMXBean();
        long up = rb.getUptime();
        r.put("jvm", Map.of("version", System.getProperty("java.version"), "total", mb(jt), "max", mb(jm), "used", mb(jt - jf),
                "usage", round((jt - jf) * 100.0 / jm), "startTime", serviceGuard.getStartTime().toString().replace('T', ' ').substring(0, 19),
                "runTime", fmt(Duration.ofMillis(up)), "home", System.getProperty("java.home")));
        OperatingSystem os = SI.getOperatingSystem();
        InetAddress ip = InetAddress.getLocalHost();
        r.put("sys", Map.of("name", ip.getHostName(), "ip", ip.getHostAddress(), "os", os.toString(), "arch", System.getProperty("os.arch"),
                "userDir", System.getProperty("user.dir")));
        List<Map<String, Object>> disks = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (OSFileStore fs : os.getFileSystem().getFileStores()) {
            if (fs.getTotalSpace() <= 0 || !seen.add(fs.getMount())) continue;
            if (fs.getMount().startsWith("/proc") || fs.getMount().startsWith("/sys") || fs.getMount().startsWith("/dev")) continue;
            long t = fs.getTotalSpace(), f = fs.getUsableSpace();
            disks.add(Map.of("dir", fs.getMount(), "type", fs.getType(), "total", gb(t), "free", gb(f), "used", gb(t - f), "usage", round((t - f) * 100.0 / t)));
            if (disks.size() >= 6) break;
        }
        r.put("disks", disks);
        return R.ok(r);
    }

    /** 受监控核心服务列表（健康状态、自动恢复策略、自愈记录） */
    @GetMapping("/health")
    @Perm("monitor:server:list")
    public R<List<SysServiceMonitor>> health() {
        List<SysServiceMonitor> l = serviceGuard.list();
        if (l.stream().anyMatch(x -> x.getLastCheckTime() == null)) { sysTask.healthCheck(); l = serviceGuard.list(); }
        return R.ok(l);
    }

    @PostMapping("/health/check")
    @Perm("monitor:server:list")
    @Log(title = "服务监控", type = Log.BizType.OTHER, saveParam = false)
    public R<String> check() { String m = sysTask.healthCheck(); return R.ok(m, m); }

    @PutMapping("/health/{id}/autoRecover/{flag}")
    @Perm("monitor:server:recover")
    @Log(title = "服务监控·自动恢复策略", type = Log.BizType.UPDATE)
    public R<SysServiceMonitor> autoRecover(@PathVariable Long id, @PathVariable Integer flag) {
        return R.ok(flag == 1 ? "已开启自动启动恢复" : "已关闭自动启动恢复", serviceGuard.toggleAuto(id, flag));
    }

    @PostMapping("/health/{id}/recover")
    @Perm("monitor:server:recover")
    @Log(title = "服务监控·手动恢复", type = Log.BizType.OTHER)
    public R<SysServiceMonitor> recover(@PathVariable Long id) {
        SysServiceMonitor s = serviceGuard.manualRecover(id);
        return R.ok("DOWN".equals(s.getStatus()) ? "恢复失败，请查看详情" : "服务已恢复运行", s);
    }

    @PostMapping("/health/{id}/drill")
    @Perm("monitor:server:recover")
    @Log(title = "服务监控·故障演练", type = Log.BizType.OTHER)
    public R<SysServiceMonitor> drill(@PathVariable Long id) {
        SysServiceMonitor s = serviceGuard.drill(id);
        return R.ok("DOWN".equals(s.getStatus()) ? "已模拟故障，当前未开启自动恢复，请手动恢复" : "故障演练完成：守护进程已检测异常并自动恢复", s);
    }

    @GetMapping("/online")
    @Perm("monitor:online:list")
    public R<List<Map<String, Object>>> online(@RequestParam(required = false) String username) {
        List<Map<String, Object>> list = new ArrayList<>();
        Set<String> keys = redisCache.keys(TokenService.KEY_PREFIX + "*");
        if (keys != null) for (String k : keys) {
            LoginUser u = redisCache.get(k, LoginUser.class);
            if (u == null) continue;
            if (username != null && !username.isBlank() && !u.getUsername().contains(username)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("sessionId", tokenService.sessionId(u.getToken()));
            m.put("tokenMask", tokenService.maskToken(u.getToken()));
            m.put("username", u.getUsername());
            m.put("nickname", u.getNickname());
            m.put("userType", u.getUserType());
            m.put("ip", u.getIp());
            m.put("browser", u.getBrowser());
            m.put("os", u.getOs());
            m.put("rememberMe", u.isRememberMe());
            m.put("loginTime", u.getLoginTime());
            m.put("expireTime", u.getExpireTime());
            list.add(m);
        }
        list.sort((a, b) -> Long.compare((Long) b.get("loginTime"), (Long) a.get("loginTime")));
        return R.ok(list);
    }

    @DeleteMapping("/online/{sessionId}")
    @Perm("monitor:online:forceLogout")
    @Log(title = "在线用户", type = Log.BizType.FORCE)
    public R<Void> forceLogout(@PathVariable String sessionId) {
        tokenService.removeBySessionId(sessionId);
        return R.okMsg("已强制下线");
    }

    private static double round(double d) { return Math.round(d * 100) / 100.0; }
    private static double gb(long b) { return round(b / 1073741824.0); }
    private static double mb(long b) { return round(b / 1048576.0); }
    private static String fmt(Duration d) { return d.toDays() + "天" + d.toHoursPart() + "小时" + d.toMinutesPart() + "分钟"; }
}
