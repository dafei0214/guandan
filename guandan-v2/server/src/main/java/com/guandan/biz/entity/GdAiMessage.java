package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 掼蛋 AI 知识助手问答消息与审计 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_ai_message")
public class GdAiMessage extends BaseEntity {
    private Long sessionId;
    private Long memberId;
    @ExcelProperty("角色") private String role;
    @QueryType(QueryType.Type.LIKE) @ExcelProperty("消息内容") private String content;
    @QueryType(QueryType.Type.IGNORE) private String citationsJson;
    @ExcelProperty("意图") private String intent;
    @ExcelProperty("模型") private String modelName;
    @ExcelProperty("耗时ms") private Integer latencyMs;
    @ExcelProperty("反馈") private Integer feedback;
    private String feedbackNote;
    private Long convertedFaqId;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) private String questionText;
}
