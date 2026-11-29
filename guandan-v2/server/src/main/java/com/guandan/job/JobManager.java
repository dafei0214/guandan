package com.guandan.job;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.SpringUtils;
import com.guandan.system.entity.SysJob;
import com.guandan.system.entity.SysJobLog;
import com.guandan.system.mapper.SysJobLogMapper;
import com.guandan.system.mapper.SysJobMapper;
import com.guandan.system.service.AsyncLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.stereotype.Component;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 动态定时任务管理：启动/停止/立即执行/运行日志；应用启动时自动恢复“运行中”状态的任务。
 * 调用目标格式：beanName.method() 或 beanName.method('参数')，仅允许 com.guandan.job.task 包下的任务 Bean。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JobManager {
    private static final Pattern TARGET = Pattern.compile("^([a-zA-Z][\\w]*)\\.([a-zA-Z][\\w]*)\\((.*)\\)$");
    private final SysJobMapper jobMapper;
    private final SysJobLogMapper jobLogMapper;
    private final AsyncLogService asyncLogService;
    private final Map<Long, ScheduledFuture<?>> futures = new ConcurrentHashMap<>();
    private final Set<Long> running = ConcurrentHashMap.newKeySet();
    private ThreadPoolTaskScheduler scheduler;

    private synchronized ThreadPoolTaskScheduler scheduler() {
        if (scheduler == null || scheduler.getScheduledExecutor().isShutdown()) {
            scheduler = new ThreadPoolTaskScheduler();
            scheduler.setPoolSize(6);
            scheduler.setThreadNamePrefix("gd-job-");
            scheduler.setErrorHandler(t -> log.error("定时任务异常", t));
            scheduler.initialize();
        }
        return scheduler;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void restoreOnStartup() {
        int n = recover();
        log.info("定时任务自动恢复完成，已启动 {} 个任务", n);
    }

    /** 恢复所有应运行但未调度的任务，返回恢复数量（健康检查也会调用） */
    public synchronized int recover() {
        int n = 0;
        for (SysJob j : jobMapper.selectList(new LambdaQueryWrapper<SysJob>().eq(SysJob::getStatus, 0))) {
            ScheduledFuture<?> f = futures.get(j.getId());
            if (f == null || f.isCancelled() || f.isDone()) {
                try { schedule(j); n++; } catch (Exception e) { log.warn("任务 {} 恢复失败：{}", j.getJobName(), e.getMessage()); }
            }
        }
        return n;
    }

    public synchronized void schedule(SysJob job) {
        unschedule(job.getId());
        if (job.getStatus() == null || job.getStatus() != 0) return;
        validate(job.getInvokeTarget(), job.getCronExpression());
        ScheduledFuture<?> f = scheduler().schedule(() -> execute(job.getId(), "定时触发"),
                new CronTrigger(job.getCronExpression(), TimeZone.getTimeZone("Asia/Shanghai")));
        futures.put(job.getId(), f);
    }

    public synchronized void unschedule(Long jobId) {
        ScheduledFuture<?> f = futures.remove(jobId);
        if (f != null) f.cancel(false);
    }

    public boolean isScheduled(Long jobId) {
        ScheduledFuture<?> f = futures.get(jobId);
        return f != null && !f.isCancelled() && !f.isDone();
    }

    /** 停止全部调度（故障演练用，健康守护会自动恢复） */
    public synchronized void unscheduleAll() { new ArrayList<>(futures.keySet()).forEach(this::unschedule); }

    /** 状态为“正常”、应处于调度中的任务数 */
    public int enabledCount() { return Math.toIntExact(jobMapper.selectCount(new LambdaQueryWrapper<SysJob>().eq(SysJob::getStatus, 0))); }

    public int scheduledCount() { return (int) futures.values().stream().filter(f -> !f.isCancelled() && !f.isDone()).count(); }

    public void runOnce(Long jobId) {
        scheduler().execute(() -> execute(jobId, "手动执行"));
    }

    public void execute(Long jobId, String triggerType) {
        SysJob job = jobMapper.selectById(jobId);
        if (job == null) return;
        boolean noConcurrent = job.getConcurrent() != null && job.getConcurrent() == 0;
        if (noConcurrent && !running.add(jobId)) {
            log.info("任务 {} 正在执行，跳过本次（禁止并发）", job.getJobName());
            return;
        }
        SysJobLog l = new SysJobLog();
        l.setJobId(jobId);
        l.setJobName(job.getJobName());
        l.setInvokeTarget(job.getInvokeTarget());
        l.setTriggerType(triggerType);
        l.setStartTime(LocalDateTime.now());
        try {
            Object r = invoke(job.getInvokeTarget());
            l.setStatus(0);
            l.setMessage(r == null ? "执行成功" : String.valueOf(r));
        } catch (Throwable e) {
            Throwable c = e.getCause() != null ? e.getCause() : e;
            l.setStatus(1);
            l.setMessage("执行失败：" + c.getMessage());
            StringWriter sw = new StringWriter();
            c.printStackTrace(new PrintWriter(sw));
            String s = sw.toString();
            l.setExceptionInfo(s.length() > 4000 ? s.substring(0, 4000) : s);
            asyncLogService.errorLog("定时任务：" + job.getJobName(), c, "system");
        } finally {
            if (noConcurrent) running.remove(jobId);
            l.setEndTime(LocalDateTime.now());
            l.setCostTime(Duration.between(l.getStartTime(), l.getEndTime()).toMillis());
            l.setCreateTime(LocalDateTime.now());
            l.setCreateBy("system");
            if (l.getMessage() != null && l.getMessage().length() > 1000) l.setMessage(l.getMessage().substring(0, 1000));
            jobLogMapper.insert(l);
        }
    }

    public static void validate(String target, String cron) {
        if (cron == null || !CronExpression.isValidExpression(cron)) throw new BizException("Cron 表达式不正确");
        Matcher m = TARGET.matcher(target == null ? "" : target.trim());
        if (!m.matches()) throw new BizException("调用目标格式不正确，示例：sysTask.cleanDisk()");
        if (!SpringUtils.containsBean(m.group(1))) throw new BizException("调用目标 Bean 不存在：" + m.group(1));
        Object bean = SpringUtils.getBean(m.group(1));
        String pkg = org.springframework.aop.support.AopUtils.getTargetClass(bean).getPackageName();
        if (!pkg.startsWith("com.guandan.job.task")) throw new BizException("调用目标不在白名单内");
    }

    public static LocalDateTime nextFire(String cron) {
        try { return CronExpression.parse(cron).next(LocalDateTime.now()); } catch (Exception e) { return null; }
    }

    private Object invoke(String target) throws Exception {
        Matcher m = TARGET.matcher(target.trim());
        if (!m.matches()) throw new BizException("调用目标格式不正确");
        Object bean = SpringUtils.getBean(m.group(1));
        String pkg = org.springframework.aop.support.AopUtils.getTargetClass(bean).getPackageName();
        if (!pkg.startsWith("com.guandan.job.task")) throw new BizException("调用目标不在白名单内");
        List<Object> args = parseArgs(m.group(3));
        for (Method method : bean.getClass().getMethods()) {
            if (method.getName().equals(m.group(2)) && method.getParameterCount() == args.size()) {
                Object[] real = new Object[args.size()];
                Class<?>[] pts = method.getParameterTypes();
                for (int i = 0; i < pts.length; i++) {
                    Object a = args.get(i);
                    if (pts[i] == Integer.class || pts[i] == int.class) real[i] = Integer.valueOf(a.toString());
                    else if (pts[i] == Long.class || pts[i] == long.class) real[i] = Long.valueOf(a.toString());
                    else real[i] = a.toString();
                }
                return method.invoke(bean, real);
            }
        }
        throw new BizException("未找到方法：" + m.group(2));
    }

    private List<Object> parseArgs(String s) {
        List<Object> r = new ArrayList<>();
        if (s == null || s.isBlank()) return r;
        for (String p : s.split(",")) {
            p = p.trim();
            if ((p.startsWith("'") && p.endsWith("'")) || (p.startsWith("\"") && p.endsWith("\""))) r.add(p.substring(1, p.length() - 1));
            else r.add(p.replaceAll("[Ll]$", ""));
        }
        return r;
    }
}
