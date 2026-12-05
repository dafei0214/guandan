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

/** 掼蛋每日一题 / 科普闯关题库 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_kb_quiz")
public class GdKbQuiz extends BaseEntity {
    private Long categoryId;
    private Long docId;
    @ExcelProperty("出处条款") private String clauseNo;
    @ExcelProperty("题干") private String question;
    @QueryType(QueryType.Type.IGNORE) private String optionA;
    @QueryType(QueryType.Type.IGNORE) private String optionB;
    @QueryType(QueryType.Type.IGNORE) private String optionC;
    @QueryType(QueryType.Type.IGNORE) private String optionD;
    @ExcelProperty("正确答案") private String answer;
    @QueryType(QueryType.Type.IGNORE) private String explanation;
    @Dict("gd_kb_difficulty") @ExcelProperty("难度") private Integer difficulty;
    @ExcelProperty("奖励掼豆") private Integer beanReward;
    @Dict("sys_normal_disable") private Integer status;
    @TableField(exist = false) private String categoryName;
}
