package com.zhiyi.guandan.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiyi.guandan.common.OperLog;
import com.zhiyi.guandan.common.UserContext;
import com.zhiyi.guandan.entity.sys.SysOperLog;
import com.zhiyi.guandan.mapper.SysOperLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.stream.Collectors;

@Aspect
@Component
@RequiredArgsConstructor
public class OperLogAspect {
    private final SysOperLogMapper operLogMapper;
    private final ObjectMapper objectMapper;

    @Around("@annotation(operLog)")
    public Object around(ProceedingJoinPoint pjp, OperLog operLog) throws Throwable {
        long start = System.currentTimeMillis();
        int status = 1;
        String errMsg = null;
        try {
            return pjp.proceed();
        } catch (Throwable t) {
            status = 0;
            errMsg = t.getMessage();
            throw t;
        } finally {
            try {
                ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
                HttpServletRequest req = attrs != null ? attrs.getRequest() : null;
                SysOperLog log = new SysOperLog();
                log.setModule(operLog.module());
                log.setBusinessType(operLog.type());
                log.setOperName(UserContext.getUsername());
                log.setRequestMethod(req != null ? req.getMethod() : "");
                log.setRequestUrl(req != null ? req.getRequestURI() : "");
                log.setIpAddr(req != null ? req.getRemoteAddr() : "127.0.0.1");
                String params = Arrays.stream(pjp.getArgs())
                        .filter(a -> a != null && !(a instanceof MultipartFile)
                                && !a.getClass().getName().startsWith("jakarta.servlet"))
                        .map(a -> {
                            try { return objectMapper.writeValueAsString(a); }
                            catch (Exception e) { return String.valueOf(a); }
                        })
                        .collect(Collectors.joining(", "));
                log.setRequestParams(params.length() > 600 ? params.substring(0, 600) : params);
                String summary = operLog.summary().isBlank()
                        ? (operLog.module() + " - " + operLog.type())
                        : operLog.summary();
                log.setSummary(summary);
                log.setCostMs(System.currentTimeMillis() - start);
                log.setStatus(status);
                log.setErrorMsg(errMsg != null && errMsg.length() > 400 ? errMsg.substring(0, 400) : errMsg);
                log.setCreateTime(LocalDateTime.now());
                operLogMapper.insert(log);
            } catch (Exception ignored) {
            }
        }
    }
}
