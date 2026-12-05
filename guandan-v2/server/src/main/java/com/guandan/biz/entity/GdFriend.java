package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_friend")
public class GdFriend extends BaseEntity {
    private Long memberId;
    private Long friendId;
    private String alias;
    private Integer isStar;
    private Integer isBlocked;
    @TableField(exist = false) private String nickname;
    @TableField(exist = false) private String avatar;
    @TableField(exist = false) private Integer rankLevel;
    @TableField(exist = false) private String city;
}
