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
@TableName("sys_config")
public class SysConfig extends BaseEntity {
    @ExcelProperty("参数名称") private String configName;
    @ExcelProperty("参数键名") private String configKey;
    @ExcelProperty("参数键值") private String configValue;
    /** 1系统内置（不可删除） 0自定义 */
    @Dict("sys_yes_no") @ExcelProperty(value = "系统内置", converter = DictConverter.class) private Integer configType;
    @ExcelProperty("参数分组") private String configGroup;
    @ExcelProperty("备注") private String remark;
}
