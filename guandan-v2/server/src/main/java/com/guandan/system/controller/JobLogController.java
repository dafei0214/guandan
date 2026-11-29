package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.SysJobLog;
import com.guandan.system.service.SysJobLogService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/monitor/jobLog")
public class JobLogController extends BaseCrudController<SysJobLogService, SysJobLog> {
    @Override public String permPrefix() { return "monitor:jobLog"; }
    @Override public String moduleName() { return "任务运行日志"; }

    @DeleteMapping("/clean")
    @Perm("@:clean")
    @Log(type = Log.BizType.CLEAN)
    public R<Void> clean() {
        service.remove(new QueryWrapper<>());
        return R.okMsg("运行日志已清空");
    }
}
