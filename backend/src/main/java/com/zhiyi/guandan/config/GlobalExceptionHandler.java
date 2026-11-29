package com.zhiyi.guandan.config;

import com.zhiyi.guandan.common.BusinessException;
import com.zhiyi.guandan.common.R;
import com.zhiyi.guandan.common.UserContext;
import com.zhiyi.guandan.entity.sys.SysErrorLog;
import com.zhiyi.guandan.mapper.SysErrorLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {
    private final SysErrorLogMapper errorLogMapper;

    @ExceptionHandler(BusinessException.class)
    public R<Void> handleBusiness(BusinessException ex, HttpServletRequest request) {
        if (ex.getCode() >= 500) {
            recordError(ex, request, "WARN");
        }
        return R.fail(ex.getCode(), ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public R<Void> handleAll(Exception ex, HttpServletRequest request) {
        recordError(ex, request, "ERROR");
        String msg = ex.getMessage();
        return R.fail(500, "系统处理异常: " + (msg != null && msg.length() < 120 ? msg : "已记录至异常监控日志，请联系管理员"));
    }

    private void recordError(Exception ex, HttpServletRequest request, String severity) {
        try {
            SysErrorLog log = new SysErrorLog();
            log.setModule("API服务");
            log.setRequestUrl(request != null ? request.getRequestURI() : "");
            log.setRequestMethod(request != null ? request.getMethod() : "");
            log.setExceptionType(ex.getClass().getSimpleName());
            log.setErrorSummary(ex.getMessage() != null ? ex.getMessage() : ex.getClass().getName());
            StringWriter sw = new StringWriter();
            ex.printStackTrace(new PrintWriter(sw));
            String stack = sw.toString();
            log.setStackTrace(stack.length() > 4000 ? stack.substring(0, 4000) : stack);
            log.setOperName(UserContext.getUsername());
            log.setIpAddr(request != null ? request.getRemoteAddr() : "127.0.0.1");
            log.setSeverity(severity);
            log.setResolved(0);
            log.setCreateTime(LocalDateTime.now());
            errorLogMapper.insert(log);
        } catch (Exception ignored) {
        }
    }
}
