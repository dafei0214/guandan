package com.guandan.common.exception;

import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.system.service.AsyncLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** 全局异常处理：业务异常友好提示，系统异常记录到异常日志用于监控 */
@Slf4j
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {
    private final AsyncLogService asyncLogService;

    @ExceptionHandler(BizException.class)
    public R<Void> biz(BizException e) { return R.fail(e.getCode(), e.getMessage()); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public R<Void> valid(MethodArgumentNotValidException e) {
        var fe = e.getBindingResult().getFieldError();
        return R.fail(400, fe == null ? "参数校验失败" : fe.getDefaultMessage());
    }

    @ExceptionHandler(BindException.class)
    public R<Void> bind(BindException e) {
        var fe = e.getBindingResult().getFieldError();
        return R.fail(400, fe == null ? "参数校验失败" : fe.getDefaultMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    public R<Void> badRequest(Exception e) { return R.fail(400, "请求参数格式错误"); }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public R<Void> method(HttpRequestMethodNotSupportedException e) { return R.fail(405, "不支持的请求方式：" + e.getMethod()); }

    @ExceptionHandler(NoResourceFoundException.class)
    public R<Void> notFound(NoResourceFoundException e) { return R.fail(404, "接口不存在"); }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public R<Void> size(MaxUploadSizeExceededException e) { return R.fail(400, "上传文件过大"); }

    @ExceptionHandler(DuplicateKeyException.class)
    public R<Void> dup(DuplicateKeyException e) { return R.fail("数据已存在，请检查唯一字段（如账号、编码、手机号）"); }

    @ExceptionHandler(Exception.class)
    public R<Void> other(Exception e) {
        log.error("系统异常", e);
        var u = SecurityUtils.get();
        asyncLogService.errorLog("接口请求", e, u == null ? "匿名" : u.getUsername());
        return R.fail("系统繁忙，请稍后重试（异常已记录）");
    }
}
