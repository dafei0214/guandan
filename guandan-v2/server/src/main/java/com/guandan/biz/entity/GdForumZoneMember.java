package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 论坛专区成员与版主（role: 0成员 1普通版主 2首席版主） */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_forum_zone_member")
public class GdForumZoneMember extends BaseEntity {
    private Long zoneId;
    private Long memberId;
    private Integer role;
    /** 0待审 1已加入 2拒绝 3已踢出 */
    private Integer joinStatus;
    private LocalDateTime muteUntil;
    private String muteReason;
    private LocalDateTime joinTime;
    @TableField(exist = false) private String memberName;
    @TableField(exist = false) private String avatar;
    @TableField(exist = false) private Integer rankLevel;
}
