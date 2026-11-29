package com.guandan.system.controller;

import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.job.JobManager;
import com.guandan.system.entity.SysJob;
import com.guandan.system.service.SysJobService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 定时任务：任务列表、启动/停止、立即执行 */
@RestController
@RequestMapping("/api/admin/monitor/job")
@RequiredArgsConstructor
public class JobController extends BaseCrudController<SysJobService, SysJob> {
    private final JobManager jobManager;

    @Override public String permPrefix() { return "monitor:job"; }
    @Override public String moduleName() { return "定时任务"; }

    @Override
    protected void fill(List<SysJob> list) {
        for (SysJob j : list) if (j.getStatus() != null && j.getStatus() == 0) j.setNextFireTime(JobManager.nextFire(j.getCronExpression()));
    }

    @Override
    protected void beforeSave(SysJob j, boolean isAdd) {
        if (j.getInvokeTarget() != null || j.getCronExpression() != null) {
            SysJob old = isAdd ? null : service.getById(j.getId());
            JobManager.validate(j.getInvokeTarget() != null ? j.getInvokeTarget() : old.getInvokeTarget(),
                    j.getCronExpression() != null ? j.getCronExpression() : old.getCronExpression());
        }
        if (isAdd) {
            if (j.getStatus() == null) j.setStatus(1);
            if (j.getConcurrent() == null) j.setConcurrent(0);
        }
    }

    @Override
    protected void afterSave(SysJob j, boolean isAdd) {
        SysJob db = service.getById(j.getId());
        if (db.getStatus() == 0) jobManager.schedule(db); else jobManager.unschedule(db.getId());
    }

    @Override
    protected void beforeDelete(List<Long> ids) { ids.forEach(jobManager::unschedule); }

    @PutMapping("/status")
    @Perm("@:status")
    @Log(title = "定时任务", type = Log.BizType.UPDATE)
    public R<Void> status(@RequestBody SysJob body) {
        SysJob j = service.getById(body.getId());
        if (j == null) throw new BizException("任务不存在");
        j.setStatus(body.getStatus());
        service.updateById(j);
        if (j.getStatus() == 0) jobManager.schedule(j); else jobManager.unschedule(j.getId());
        return R.okMsg(j.getStatus() == 0 ? "任务已启动" : "任务已停止");
    }

    @PutMapping("/run/{id}")
    @Perm("@:status")
    @Log(title = "定时任务", type = Log.BizType.OTHER)
    public R<Void> run(@PathVariable Long id) {
        jobManager.runOnce(id);
        return R.okMsg("已触发执行，请稍后在运行日志中查看结果");
    }
}
