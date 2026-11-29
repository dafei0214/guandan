package com.guandan.common.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.guandan.common.annotation.Log;
import com.guandan.common.utils.ServletUtils;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.SysOperLog;
import com.guandan.system.service.AsyncLogService;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;

/** 操作日志切面 */
@Aspect
@Component
@RequiredArgsConstructor
public class LogAspect {
    private final AsyncLogService asyncLogService;
    private final ObjectMapper objectMapper;

    @Around("@annotation(log)")
    public Object around(ProceedingJoinPoint pjp, Log log) throws Throwable {
        long start = System.currentTimeMillis();
        SysOperLog op = new SysOperLog();
        Object result = null;
        Throwable err = null;
        try {
            result = pjp.proceed();
            return result;
        } catch (Throwable t) {
            err = t;
            throw t;
        } finally {
            try {
                HttpServletRequest req = ServletUtils.request();
                String title = log.title();
                if (title.isEmpty() && pjp.getTarget() instanceof BaseCrudController<?, ?> c) title = c.moduleName();
                op.setTitle(title);
                op.setBusinessType(log.type().code);
                MethodSignature ms = (MethodSignature) pjp.getSignature();
                op.setMethod(pjp.getTarget().getClass().getSimpleName() + "." + ms.getName() + "()");
                if (req != null) {
                    op.setRequestMethod(req.getMethod());
                    op.setOperUrl(req.getRequestURI());
                }
                op.setOperIp(ServletUtils.ip(req));
                op.setOperName(SecurityUtils.username());
                if (log.saveParam()) op.setOperParam(cut(toJson(pjp.getArgs()), 2000));
                if (result != null) op.setJsonResult(cut(toJson(result), 2000));
                op.setStatus(err == null ? 0 : 1);
                if (err != null) op.setErrorMsg(cut(err.getMessage(), 2000));
                op.setCostTime(System.currentTimeMillis() - start);
                asyncLogService.saveOperLog(op);
            } catch (Exception ignored) { }
        }
    }

    private String toJson(Object o) {
        try {
            if (o instanceof Object[] arr) {
                List<Object> l = new ArrayList<>();
                for (Object a : arr) {
                    if (a instanceof ServletRequest || a instanceof ServletResponse) continue;
                    if (a instanceof MultipartFile f) { l.add("文件:" + f.getOriginalFilename()); continue; }
                    l.add(a);
                }
                o = l.size() == 1 ? l.get(0) : l;
            }
            String s = objectMapper.writeValueAsString(o);
            return s.replaceAll("(\"(password|oldPassword|newPassword)\"\\s*:\\s*)\"[^\"]*\"", "$1\"******\"");
        } catch (Exception e) {
            return String.valueOf(o);
        }
    }

    private String cut(String s, int n) { return s == null ? null : (s.length() > n ? s.substring(0, n) : s); }
}
