package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_im_conv_member")
public class GdImConvMember extends BaseEntity {
    private Long convId;
    private Long memberId;
    /** 0成员 1群管理员 2群主 */
    private Integer role;
    private String nicknameInGroup;
    private Long lastReadSeq;
    private Integer unreadCount;
    private Integer isPinned;
    private Integer isMuted;
    private LocalDateTime muteUntil;
    private LocalDateTime joinTime;
    @TableField(exist = false) private String nickname;
    @TableField(exist = false) private String avatar;
    @TableField(exist = false) private Integer rankLevel;
}
