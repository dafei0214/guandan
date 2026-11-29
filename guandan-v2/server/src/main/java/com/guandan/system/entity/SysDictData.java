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
@TableName("sys_dict_data")
public class SysDictData extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("字典类型") private String dictType;
    @ExcelProperty("字典标签") private String dictLabel;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("字典键值") private String dictValue;
    /** 标签样式 primary/success/warning/danger/info */
    @ExcelProperty("标签样式") private String tagType;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("备注") private String remark;
}
