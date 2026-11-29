package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.SysOperLog;
import com.guandan.system.service.SysOperLogService;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/admin/log/oper")
public class OperLogController extends BaseCrudController<SysOperLogService, SysOperLog> {
    @Override public String permPrefix() { return "log:oper"; }
    @Override public String moduleName() { return "操作日志"; }

    /** 一键清空 */
    @DeleteMapping("/clean")
    @Perm("@:clean")
    @Log(type = Log.BizType.CLEAN)
    public R<Void> clean() {
        service.remove(new QueryWrapper<>());
        return R.okMsg("已清空全部操作日志");
    }

    /** 统计：今日数量、失败/未处理数量、近7日趋势 */
    @GetMapping("/stats")
    @Perm("@:list")
    public R<Map<String, Object>> stats() {
        Map<String, Object> r = new HashMap<>();
        r.put("total", service.count());
        r.put("today", service.count(new QueryWrapper<SysOperLog>().ge("create_time", LocalDate.now().atStartOfDay())));
        r.put("fail", service.count(new QueryWrapper<SysOperLog>().eq("status", 1)));
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            Map<String, Object> m = new HashMap<>();
            m.put("date", d.toString().substring(5));
            m.put("count", service.count(new QueryWrapper<SysOperLog>().ge("create_time", d.atStartOfDay()).lt("create_time", d.plusDays(1).atStartOfDay())));
            trend.add(m);
        }
        r.put("trend", trend);
        return R.ok(r);
    }
}
