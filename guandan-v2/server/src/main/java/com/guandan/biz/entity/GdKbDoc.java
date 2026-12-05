package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 掼蛋权威知识库文档与宣传专题 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_kb_doc")
public class GdKbDoc extends BaseEntity {
    private Long categoryId;
    @ExcelProperty("文档标题") private String title;
    @ExcelProperty("文件编号") private String docCode;
    @ExcelProperty("发布机构") private String authorOrg;
    @Dict("gd_kb_rule_pack") @ExcelProperty("规则口径") private String rulePack;
    @ExcelProperty("版本号") private String version;
    @QueryType(QueryType.Type.IGNORE) private String summary;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    private String tags;
    @QueryType(QueryType.Type.IGNORE) private String contentMd;
    @ExcelProperty("浏览量") private Integer viewCount;
    @ExcelProperty("点赞数") private Integer likeCount;
    @ExcelProperty("分享数") private Integer shareCount;
    private Integer isFeatured;
    private Integer isBanner;
    @Dict("gd_kb_pub_status") private Integer publishStatus;
    @ExcelProperty("切片数") private Integer chunkCount;
    private Integer sort;
    @TableField(exist = false) @ExcelProperty("分类") private String categoryName;
}
