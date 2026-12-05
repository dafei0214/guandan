package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 掼蛋 AI 知识助手会话 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_ai_session")
public class GdAiSession extends BaseEntity {
    private Long memberId;
    private String title;
    private String scene;
    private String rulePack;
    private Integer msgCount;
    private LocalDateTime lastMsgTime;
}
