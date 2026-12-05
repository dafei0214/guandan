package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_friend_apply")
public class GdFriendApply extends BaseEntity {
    private Long fromMemberId;
    private Long toMemberId;
    private String helloMsg;
    private String source;
    /** 0待处理 1同意 2拒绝 */
    private Integer status;
    private LocalDateTime handleTime;
    @TableField(exist = false) private String fromName;
    @TableField(exist = false) private String fromAvatar;
    @TableField(exist = false) private Integer fromRank;
}
