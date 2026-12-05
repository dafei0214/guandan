package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_instructor")
public class GdInstructor extends BaseEntity {
    @ExcelProperty("姓名") private String name;
    @Dict("gd_instructor_role") @ExcelProperty(value = "导师身份", converter = DictConverter.class) private Integer roleType;
    @ExcelProperty("头衔称号") private String title;
    @QueryType(QueryType.Type.IGNORE) private String avatar;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("认证编号") private String certNo;
    @Dict("gd_cert_level") @ExcelProperty(value = "认证级别", converter = DictConverter.class) private Integer certLevel;
    @Dict("sys_yes_no") @ExcelProperty(value = "官方核验", converter = DictConverter.class) private Integer verified;
    @ExcelProperty("所属组织ID") private Long orgId;
    @ExcelProperty("擅长领域") private String specialty;
    @ExcelProperty("个人简介") private String bio;
    @ExcelProperty("累计授课") private Integer courseCount;
    @ExcelProperty("执裁场次") private Integer eventCount;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) private String orgName;
}
