package com.guandan.system.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.*;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("sys_error_log")
public class SysErrorLog extends BaseEntity {
    @ExcelProperty("请求地址") private String requestUri;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("请求方式") private String requestMethod;
    @ExcelProperty("异常来源") private String source;
    @ExcelProperty("操作人员") private String username;
    @ExcelProperty("IP") private String ip;
    @ExcelProperty("异常类型") private String exceptionName;
    @ExcelProperty("异常信息") private String message;
    @QueryType(QueryType.Type.IGNORE) private String stackTrace;
    /** 0未处理 1已处理 */
    @Dict("sys_handle_status") @ExcelProperty(value = "处理状态", converter = DictConverter.class) private Integer handled;
}
