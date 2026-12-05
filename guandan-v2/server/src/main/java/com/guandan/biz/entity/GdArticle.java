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

/** 掼蛋学堂文章 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_article")
public class GdArticle extends BaseEntity {
    @ExcelProperty("标题") private String title;
    @Dict("gd_article_category") @ExcelProperty(value = "分类", converter = DictConverter.class) private Integer category;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @ExcelProperty("摘要") private String summary;
    @QueryType(QueryType.Type.IGNORE) @ExcelProperty("正文") private String content;
    @ExcelProperty("作者") private String author;
    @ExcelProperty("关联课程ID") private Long courseId;
    @ExcelProperty("阅读数") private Integer viewCount;
    @Dict("sys_yes_no") @ExcelProperty(value = "推荐", converter = DictConverter.class) private Integer recommend;
    @ExcelProperty("排序") private Integer sort;
    @Dict("gd_article_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("关联课程") private String courseName;
}
