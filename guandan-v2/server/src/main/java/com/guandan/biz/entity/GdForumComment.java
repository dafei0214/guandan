package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/** 论坛二级楼中楼评论 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_forum_comment")
public class GdForumComment extends BaseEntity {
    private Long postId;
    private Long zoneId;
    private Long memberId;
    private Long rootId;
    private Long parentId;
    private Long replyToMemberId;
    private String content;
    private Integer floorNo;
    private Integer likeCount;
    /** 0正常 1作者自删 2版主删除 */
    private Integer status;
    private String delReason;

    @TableField(exist = false) private String authorName;
    @TableField(exist = false) private String authorAvatar;
    @TableField(exist = false) private Integer authorRank;
    @TableField(exist = false) private Integer authorZoneRole;
    @TableField(exist = false) private String replyToName;
    @TableField(exist = false) private Boolean liked;
    @TableField(exist = false) private List<GdForumComment> replies;
}
