package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_forum_react")
public class GdForumReact extends BaseEntity {
    private Integer targetType; // 1帖 2评
    private Long targetId;
    private Long memberId;
    private Integer reactType;  // 1赞 2藏
}
