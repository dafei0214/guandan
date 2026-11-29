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
@TableName("sys_login_log")
public class SysLoginLog extends BaseEntity {
    @ExcelProperty("登录账号") private String username;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("用户类型") private String userType;
    @ExcelProperty("登录IP") private String ip;
    @ExcelProperty("登录地点") private String location;
    @ExcelProperty("浏览器") private String browser;
    @ExcelProperty("操作系统") private String os;
    @Dict("sys_common_status") @ExcelProperty(value = "登录状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("提示消息") private String msg;
}
