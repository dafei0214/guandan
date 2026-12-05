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

/** 知识库语义切片（MySQL 8 ngram 全文检索 + RAG 引用溯源） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_kb_chunk")
public class GdKbChunk extends BaseEntity {
    private Long docId;
    private Long categoryId;
    @Dict("gd_kb_rule_pack") @ExcelProperty("规则口径") private String rulePack;
    @ExcelProperty("章节") private String chapter;
    @ExcelProperty("条款号") private String clauseNo;
    @ExcelProperty("切片标题") private String title;
    @QueryType(QueryType.Type.LIKE) private String content;
    @ExcelProperty("关键词") private String keywords;
    private Integer sort;
    @Dict("sys_normal_disable") private Integer status;
    @TableField(exist = false) private String docTitle;
    @TableField(exist = false) private String docCode;
    @TableField(exist = false) private Double score;
}
