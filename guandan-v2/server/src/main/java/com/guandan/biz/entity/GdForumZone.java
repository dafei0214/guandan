package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 掼蛋论坛专区 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_forum_zone")
public class GdForumZone extends BaseEntity {
    @ExcelProperty("专区名称") private String name;
    @ExcelProperty("标识") private String slug;
    private String icon;
    @ExcelProperty("简介") private String intro;
    private String notice;
    /** 0自由加入 1需审核 */
    private Integer joinMode;
    /** 1必须加入后发帖/回复 0否 */
    private Integer needJoinPost;
    /** 0全员可发 1仅版主/官方 */
    private Integer postMode;
    @ExcelProperty("成员数") private Integer memberCount;
    @ExcelProperty("帖子数") private Integer postCount;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") private Integer status;
    @TableField(exist = false) private Boolean joined;
    @TableField(exist = false) private Integer myRole; // 0成员 1普通版主 2首席版主
}
