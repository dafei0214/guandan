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
@TableName("sys_oper_log")
public class SysOperLog extends BaseEntity {
    @ExcelProperty("操作模块") private String title;
    @Dict("sys_oper_type") @ExcelProperty(value = "业务类型", converter = DictConverter.class) private Integer businessType;
    @ExcelProperty("请求方法") private String method;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("请求方式") private String requestMethod;
    @ExcelProperty("操作人员") private String operName;
    @ExcelProperty("请求地址") private String operUrl;
    @ExcelProperty("操作IP") private String operIp;
    @ExcelProperty("请求参数") private String operParam;
    @ExcelProperty("返回结果") private String jsonResult;
    @Dict("sys_common_status") @ExcelProperty(value = "操作状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("错误消息") private String errorMsg;
    @ExcelProperty("耗时(毫秒)") private Long costTime;
}
