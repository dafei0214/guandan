package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.*;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 基地牌桌 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_base_table")
public class GdBaseTable extends BaseEntity {
    @ExcelProperty("基地ID") private Long baseId;
    @ExcelProperty("牌桌名称") private String tableName;
    @Dict("gd_table_type") @ExcelProperty(value = "类型", converter = DictConverter.class) private Integer tableType;
    @ExcelProperty("容纳人数") private Integer capacity;
    @ExcelProperty("到店参考价") private BigDecimal price;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("排序") private Integer sort;
    @ExcelProperty("备注") private String remark;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
}
