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
@TableName("sys_menu")
public class SysMenu extends BaseEntity {
    private Long parentId;
    private String menuName;
    /** M目录 C菜单 F按钮 */
    @QueryType(QueryType.Type.EQ) private String menuType;
    private String path;
    private String component;
    private String perms;
    private String icon;
    private Integer sort;
    /** 0显示 1隐藏 */
    private Integer visible;
    private Integer status;
    private String remark;
    @TableField(exist = false) private List<SysMenu> children;
}
