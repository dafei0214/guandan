package com.guandan.system.service;

import com.guandan.common.utils.ServletUtils;
import com.guandan.system.entity.SysErrorLog;
import com.guandan.system.entity.SysLoginLog;
import com.guandan.system.entity.SysOperLog;
import com.guandan.system.mapper.SysErrorLogMapper;
import com.guandan.system.mapper.SysLoginLogMapper;
import com.guandan.system.mapper.SysOperLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;

/** 异步写入登录/操作/异常日志 */
@Service
@RequiredArgsConstructor
public class AsyncLogService {
    private final SysOperLogMapper operLogMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final SysErrorLogMapper errorLogMapper;

    @Async
    public void saveOperLog(SysOperLog log) {
        log.setCreateTime(LocalDateTime.now());
        log.setCreateBy(log.getOperName());
        operLogMapper.insert(log);
    }

    /** 登录日志需在请求线程内获取请求信息，再异步写入 */
    public void loginLog(String username, String userType, boolean success, String msg) {
        HttpServletRequest req = ServletUtils.request();
        String ua = req == null ? null : req.getHeader("User-Agent");
        SysLoginLog l = new SysLoginLog();
        l.setUsername(username);
        l.setUserType(userType);
        l.setIp(ServletUtils.ip(req));
        l.setLocation(ServletUtils.ipLocation(l.getIp()));
        l.setBrowser(ServletUtils.browser(ua));
        l.setOs(ServletUtils.os(ua));
        l.setStatus(success ? 0 : 1);
        l.setMsg(msg);
        l.setCreateTime(LocalDateTime.now());
        l.setCreateBy(username);
        saveLoginLog(l);
    }

    @Async
    public void saveLoginLog(SysLoginLog l) { loginLogMapper.insert(l); }

    public void errorLog(String source, Throwable e, String username) {
        HttpServletRequest req = ServletUtils.request();
        SysErrorLog l = new SysErrorLog();
        l.setSource(source);
        if (req != null) { l.setRequestUri(req.getRequestURI()); l.setRequestMethod(req.getMethod()); }
        l.setIp(ServletUtils.ip(req));
        l.setUsername(username);
        l.setExceptionName(e.getClass().getName());
        String msg = e.getMessage();
        l.setMessage(msg == null ? null : (msg.length() > 1000 ? msg.substring(0, 1000) : msg));
        StringWriter sw = new StringWriter();
        e.printStackTrace(new PrintWriter(sw));
        String st = sw.toString();
        l.setStackTrace(st.length() > 15000 ? st.substring(0, 15000) : st);
        l.setHandled(0);
        l.setCreateTime(LocalDateTime.now());
        l.setCreateBy(username);
        saveErrorLog(l);
    }

    @Async
    public void saveErrorLog(SysErrorLog l) {
        try { errorLogMapper.insert(l); } catch (Exception ignored) { }
    }
}
