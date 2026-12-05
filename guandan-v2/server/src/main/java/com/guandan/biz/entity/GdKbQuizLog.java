package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;

/** 会员科普答题记录 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_kb_quiz_log")
public class GdKbQuizLog extends BaseEntity {
    private Long memberId;
    private Long quizId;
    private String chosen;
    private Integer isCorrect;
    private Integer beansAwarded;
    private LocalDate answerDate;
}
