package com.guandan.system.controller;

import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.utils.RedisCache;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.TokenService;
import com.guandan.job.HealthMonitor;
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
    private final HealthMonitor healthMonitor;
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
                "usage", round((jt - jf) * 100.0 / jm), "startTime", healthMonitor.getStartTime().toString().replace('T', ' ').substring(0, 19),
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

    @GetMapping("/health")
    @Perm("monitor:server:list")
    public R<List<HealthMonitor.Item>> health() {
        if (healthMonitor.all().isEmpty()) sysTask.healthCheck();
        return R.ok(healthMonitor.all());
    }

    @PostMapping("/health/check")
    @Perm("monitor:server:list")
    @Log(title = "服务监控", type = Log.BizType.OTHER, saveParam = false)
    public R<String> check() { return R.ok(sysTask.healthCheck()); }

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
            m.put("token", u.getToken());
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

    @DeleteMapping("/online/{token}")
    @Perm("monitor:online:forceLogout")
    @Log(title = "在线用户", type = Log.BizType.FORCE)
    public R<Void> forceLogout(@PathVariable String token) { tokenService.remove(token); return R.okMsg("已强制下线"); }

    private static double round(double d) { return Math.round(d * 100) / 100.0; }
    private static double gb(long b) { return round(b / 1073741824.0); }
    private static double mb(long b) { return round(b / 1048576.0); }
    private static String fmt(Duration d) { return d.toDays() + "天" + d.toHoursPart() + "小时" + d.toMinutesPart() + "分钟"; }
}
