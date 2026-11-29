package com.zhiyi.guandan.controller.sys;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.sys.SysErrorLog;
import com.zhiyi.guandan.entity.sys.SysLoginLog;
import com.zhiyi.guandan.entity.sys.SysOperLog;
import com.zhiyi.guandan.mapper.SysErrorLogMapper;
import com.zhiyi.guandan.mapper.SysLoginLogMapper;
import com.zhiyi.guandan.mapper.SysOperLogMapper;
import com.zhiyi.guandan.util.ExcelUtil;
import com.zhiyi.guandan.util.SortHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/sys/logs")
@RequiredArgsConstructor
public class SysLogController {
    private final SysLoginLogMapper loginLogMapper;
    private final SysOperLogMapper operLogMapper;
    private final SysErrorLogMapper errorLogMapper;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ==================== 登录日志 ====================
    @GetMapping("/login")
    @RequirePerm("sys:log:list")
    public R<PageResult<SysLoginLog>> loginLogs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysLoginLog> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("username", keyword).or().like("ip_addr", keyword).or().like("message", keyword));
        }
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "username", "username", "status", "status", "createTime", "create_time"));
        return R.ok(PageResult.of(loginLogMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @DeleteMapping("/login/clear")
    @RequirePerm("sys:log:clear")
    @OperLog(module = "日志管理", type = "一键清空", summary = "管理员一键清空全部登录日志")
    public R<Void> clearLoginLogs() {
        loginLogMapper.delete(null);
        return R.ok("登录日志已一键清空", null);
    }

    @GetMapping("/login/export")
    @RequirePerm("sys:log:export")
    public void exportLoginLogs(HttpServletResponse response) throws IOException {
        List<SysLoginLog> list = loginLogMapper.selectList(new QueryWrapper<SysLoginLog>().orderByDesc("create_time"));
        List<String> headers = List.of("日志ID", "登录账号", "登录IP", "地点", "浏览器", "操作系统", "登录状态", "友好提示信息", "登录时间");
        List<List<Object>> rows = list.stream().map(l -> List.<Object>of(
                l.getId(), l.getUsername(), Objects.toString(l.getIpAddr(), ""), Objects.toString(l.getLocation(), ""),
                Objects.toString(l.getBrowser(), ""), Objects.toString(l.getOs(), ""),
                Integer.valueOf(1).equals(l.getStatus()) ? "成功" : "失败",
                Objects.toString(l.getMessage(), ""), l.getCreateTime() != null ? l.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "系统登录日志", "登录日志", headers, rows);
    }

    // ==================== 操作日志 ====================
    @GetMapping("/oper")
    @RequirePerm("sys:log:list")
    public R<PageResult<SysOperLog>> operLogs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysOperLog> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("oper_name", keyword).or().like("summary", keyword).or().like("request_url", keyword));
        }
        if (module != null && !module.isBlank()) qw.eq("module", module);
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "module", "module", "operName", "oper_name",
                "costMs", "cost_ms", "status", "status", "createTime", "create_time"));
        return R.ok(PageResult.of(operLogMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @DeleteMapping("/oper/clear")
    @RequirePerm("sys:log:clear")
    public R<Void> clearOperLogs() {
        operLogMapper.delete(null);
        return R.ok("操作日志已一键清空", null);
    }

    @GetMapping("/oper/export")
    @RequirePerm("sys:log:export")
    public void exportOperLogs(HttpServletResponse response) throws IOException {
        List<SysOperLog> list = operLogMapper.selectList(new QueryWrapper<SysOperLog>().orderByDesc("create_time"));
        List<String> headers = List.of("ID", "功能模块", "操作类型", "操作人", "请求方式", "接口地址", "友好业务描述", "耗时(ms)", "状态", "操作时间");
        List<List<Object>> rows = list.stream().map(l -> List.<Object>of(
                l.getId(), l.getModule(), l.getBusinessType(), Objects.toString(l.getOperName(), ""),
                Objects.toString(l.getRequestMethod(), ""), Objects.toString(l.getRequestUrl(), ""),
                Objects.toString(l.getSummary(), ""), l.getCostMs(),
                Integer.valueOf(1).equals(l.getStatus()) ? "正常" : "异常",
                l.getCreateTime() != null ? l.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "系统操作日志", "操作日志", headers, rows);
    }

    // ==================== 异常日志（系统运行状态监控） ====================
    @GetMapping("/error")
    @RequirePerm("sys:log:list")
    public R<PageResult<SysErrorLog>> errorLogs(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) Integer resolved,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysErrorLog> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("error_summary", keyword).or().like("exception_type", keyword).or().like("request_url", keyword));
        }
        if (severity != null && !severity.isBlank()) qw.eq("severity", severity);
        if (resolved != null) qw.eq("resolved", resolved);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "severity", "severity", "resolved", "resolved", "createTime", "create_time"));
        return R.ok(PageResult.of(errorLogMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PutMapping("/error/{id}/resolve")
    @RequirePerm("sys:log:list")
    @OperLog(module = "异常监控", type = "标记处理", summary = "将系统异常日志标记为已处理")
    public R<Void> resolveError(@PathVariable Long id) {
        SysErrorLog log = errorLogMapper.selectById(id);
        if (log != null) {
            log.setResolved(1);
            errorLogMapper.updateById(log);
        }
        return R.ok("已标记为已处理", null);
    }

    @DeleteMapping("/error/clear")
    @RequirePerm("sys:log:clear")
    @OperLog(module = "日志管理", type = "一键清空", summary = "管理员一键清空全部异常监控日志")
    public R<Void> clearErrorLogs() {
        errorLogMapper.delete(null);
        return R.ok("异常日志已一键清空", null);
    }

    @GetMapping("/error/export")
    @RequirePerm("sys:log:export")
    public void exportErrorLogs(HttpServletResponse response) throws IOException {
        List<SysErrorLog> list = errorLogMapper.selectList(new QueryWrapper<SysErrorLog>().orderByDesc("create_time"));
        List<String> headers = List.of("ID", "来源模块", "异常级别", "异常类型", "友好异常摘要", "触发接口", "操作人", "处理状态", "发生时间");
        List<List<Object>> rows = list.stream().map(l -> List.<Object>of(
                l.getId(), Objects.toString(l.getModule(), ""), l.getSeverity(),
                Objects.toString(l.getExceptionType(), ""), l.getErrorSummary(),
                Objects.toString(l.getRequestUrl(), ""), Objects.toString(l.getOperName(), ""),
                Integer.valueOf(1).equals(l.getResolved()) ? "已处理" : "待处理",
                l.getCreateTime() != null ? l.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "系统异常监控日志", "异常日志", headers, rows);
    }

    @GetMapping("/error/stats")
    @RequirePerm("sys:log:list")
    public R<Map<String, Object>> errorStats() {
        long total = errorLogMapper.selectCount(null);
        long unresolved = errorLogMapper.selectCount(new QueryWrapper<SysErrorLog>().eq("resolved", 0));
        long critical = errorLogMapper.selectCount(new QueryWrapper<SysErrorLog>().eq("severity", "CRITICAL").eq("resolved", 0));
        long today = errorLogMapper.selectCount(new QueryWrapper<SysErrorLog>().ge("create_time", LocalDateTime.now().toLocalDate().atStartOfDay()));
        String healthLevel = critical > 0 ? "告警" : (unresolved > 5 ? "关注" : "健康");
        return R.ok(Map.of(
                "total", total,
                "unresolved", unresolved,
                "critical", critical,
                "today", today,
                "healthLevel", healthLevel
        ));
    }
}
