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
@TableName("sys_dict_type")
public class SysDictType extends BaseEntity {
    @ExcelProperty("字典名称") private String dictName;
    @ExcelProperty("字典类型") private String dictType;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("备注") private String remark;
}
