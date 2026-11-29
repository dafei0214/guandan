package com.zhiyi.guandan.controller.sys;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.sys.SysJob;
import com.zhiyi.guandan.entity.sys.SysJobLog;
import com.zhiyi.guandan.entity.sys.SysServiceMonitor;
import com.zhiyi.guandan.mapper.SysJobLogMapper;
import com.zhiyi.guandan.mapper.SysJobMapper;
import com.zhiyi.guandan.mapper.SysServiceMonitorMapper;
import com.zhiyi.guandan.service.JobSchedulerService;
import com.zhiyi.guandan.util.SortHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sys")
@RequiredArgsConstructor
public class SysJobMonitorController {
    private final SysJobMapper jobMapper;
    private final SysJobLogMapper jobLogMapper;
    private final SysServiceMonitorMapper monitorMapper;
    private final JobSchedulerService schedulerService;

    // ==================== 定时任务列表与启停 ====================
    @GetMapping("/jobs")
    @RequirePerm("sys:job:list")
    public R<PageResult<SysJob>> listJobs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysJob> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("job_name", keyword).or().like("invoke_target", keyword));
        }
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "jobName", "job_name", "status", "status",
                "lastRunTime", "last_run_time", "createTime", "create_time"));
        return R.ok(PageResult.of(jobMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/jobs")
    @RequirePerm("sys:job:add")
    @OperLog(module = "定时任务", type = "新增", summary = "新增定时调度任务")
    public R<SysJob> createJob(@RequestBody SysJob job) {
        if (job.getStatus() == null) job.setStatus(1);
        job.setCreateTime(LocalDateTime.now());
        job.setUpdateTime(LocalDateTime.now());
        jobMapper.insert(job);
        schedulerService.scheduleJob(job);
        return R.ok("任务创建成功", job);
    }

    @PutMapping("/jobs/{id}")
    @RequirePerm("sys:job:edit")
    @OperLog(module = "定时任务", type = "修改", summary = "更新定时任务Cron配置")
    public R<SysJob> updateJob(@PathVariable Long id, @RequestBody SysJob job) {
        job.setId(id);
        job.setUpdateTime(LocalDateTime.now());
        jobMapper.updateById(job);
        SysJob latest = jobMapper.selectById(id);
        schedulerService.scheduleJob(latest);
        return R.ok("任务更新成功", latest);
    }

    @PutMapping("/jobs/{id}/status")
    @RequirePerm("sys:job:edit")
    @OperLog(module = "定时任务", type = "启停切换", summary = "启动或停止定时任务")
    public R<SysJob> toggleStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        SysJob job = jobMapper.selectById(id);
        if (job == null) throw new BusinessException("任务不存在");
        int st = body.getOrDefault("status", 0);
        job.setStatus(st);
        job.setUpdateTime(LocalDateTime.now());
        jobMapper.updateById(job);
        if (st == 1) {
            schedulerService.scheduleJob(job);
        } else {
            schedulerService.cancelJob(id);
        }
        return R.ok(st == 1 ? "任务已启动" : "任务已停止", job);
    }

    @PostMapping("/jobs/{id}/run")
    @RequirePerm("sys:job:run")
    @OperLog(module = "定时任务", type = "立即执行", summary = "手动触发执行定时任务一次")
    public R<SysJobLog> runNow(@PathVariable Long id) {
        SysJobLog log = schedulerService.runJobNow(id);
        return R.ok("任务已触发执行完成", log);
    }

    @DeleteMapping("/jobs/{id}")
    @RequirePerm("sys:job:delete")
    @OperLog(module = "定时任务", type = "删除", summary = "删除定时任务")
    public R<Void> deleteJob(@PathVariable Long id) {
        schedulerService.cancelJob(id);
        jobMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    // ==================== 定时任务运行日志（一键清空） ====================
    @GetMapping("/jobs/logs")
    @RequirePerm("sys:job:list")
    public R<PageResult<SysJobLog>> listJobLogs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysJobLog> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("job_name", keyword).or().like("output_message", keyword));
        }
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "jobName", "job_name", "durationMs", "duration_ms",
                "status", "status", "createTime", "create_time"));
        return R.ok(PageResult.of(jobLogMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @DeleteMapping("/jobs/logs/clear")
    @RequirePerm("sys:job:log:clear")
    @OperLog(module = "定时任务", type = "一键清空", summary = "管理员一键清空任务运行日志")
    public R<Void> clearJobLogs() {
        jobLogMapper.delete(null);
        return R.ok("定时任务运行日志已一键清空", null);
    }

    // ==================== 服务运行监控与自动启动恢复 ====================
    @GetMapping("/monitor/overview")
    @RequirePerm("sys:monitor:view")
    public R<Map<String, Object>> monitorOverview() {
        List<SysServiceMonitor> services = monitorMapper.selectList(new QueryWrapper<SysServiceMonitor>().orderByAsc("id"));
        return R.ok(Map.of(
                "runtime", schedulerService.getServerRuntimeMetrics(),
                "services", services
        ));
    }

    @PostMapping("/monitor/check-all")
    @RequirePerm("sys:monitor:recover")
    @OperLog(module = "服务监控", type = "全量巡检", summary = "立即执行服务运行状态巡检与自动恢复")
    public R<String> checkAll() {
        String msg = schedulerService.runServiceHealthCheckAndRecover();
        return R.ok(msg, msg);
    }

    @PutMapping("/monitor/{id}/auto-recover")
    @RequirePerm("sys:monitor:recover")
    @OperLog(module = "服务监控", type = "策略调整", summary = "开启或关闭服务自动启动恢复策略")
    public R<SysServiceMonitor> toggleAutoRecover(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        SysServiceMonitor svc = monitorMapper.selectById(id);
        if (svc == null) throw new BusinessException("监控项不存在");
        svc.setAutoRecover(body.getOrDefault("autoRecover", 1));
        monitorMapper.updateById(svc);
        return R.ok("自动恢复策略已更新", svc);
    }

    @PostMapping("/monitor/{id}/simulate-fault")
    @RequirePerm("sys:monitor:recover")
    @OperLog(module = "服务监控", type = "故障演练", summary = "模拟子服务异常停止，验证自动启动恢复机制")
    public R<SysServiceMonitor> simulateFault(@PathVariable Long id) {
        SysServiceMonitor svc = monitorMapper.selectById(id);
        if (svc == null) throw new BusinessException("监控项不存在");
        svc.setStatus("DOWN");
        svc.setLastCheckTime(LocalDateTime.now());
        svc.setHealthDetail("【故障演练】检测到服务进程异常退出，等待自愈守护拉起...");
        monitorMapper.updateById(svc);
        if (Integer.valueOf(1).equals(svc.getAutoRecover())) {
            // 开启自动启动恢复时立即自动拉起并记录自愈日志
            schedulerService.performRecovery(svc);
            return R.ok("已触发故障演练，自愈守卫检测到异常并自动拉起恢复成功！", svc);
        }
        return R.ok("已模拟服务故障停止（当前未开启自动恢复，请点击手动拉起或开启自动恢复）", svc);
    }

    @PostMapping("/monitor/{id}/recover")
    @RequirePerm("sys:monitor:recover")
    @OperLog(module = "服务监控", type = "恢复启动", summary = "手动触发服务启动恢复")
    public R<SysServiceMonitor> manualRecover(@PathVariable Long id) {
        SysServiceMonitor svc = monitorMapper.selectById(id);
        if (svc == null) throw new BusinessException("监控项不存在");
        schedulerService.performRecovery(svc);
        return R.ok("服务已恢复运行", svc);
    }
}
