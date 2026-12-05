package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_im_conv")
public class GdImConv extends BaseEntity {
    /** 1好友单聊 2多人群聊 3陌生人私信 */
    private Integer convType;
    private String bizKey;
    private Long lastMsgSeq;
    private String lastMsgPreview;
    private LocalDateTime lastMsgTime;
    private Integer status;
}
