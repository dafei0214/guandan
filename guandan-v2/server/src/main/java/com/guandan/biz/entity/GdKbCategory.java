package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 掼蛋知识库分类 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_kb_category")
public class GdKbCategory extends BaseEntity {
    @ExcelProperty("分类名称") private String name;
    @ExcelProperty("分类编码") private String code;
    private String icon;
    @ExcelProperty("简介") private String summary;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") private Integer status;
    @TableField(exist = false) private Long docCount;
}
