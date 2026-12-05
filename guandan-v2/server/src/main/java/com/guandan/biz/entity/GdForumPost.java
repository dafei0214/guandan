package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 掼蛋论坛帖子 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_forum_post")
public class GdForumPost extends BaseEntity {
    private Long zoneId;
    private Long memberId;
    @ExcelProperty("标题") private String title;
    @QueryType(QueryType.Type.LIKE) private String content;
    @QueryType(QueryType.Type.IGNORE) private String imagesJson;
    private String tags;
    private String refType;
    private Long refId;
    /** 0普通 1专区置顶 2全站置顶 */
    @Dict("gd_forum_pin_level") @ExcelProperty("置顶") private Integer pinLevel;
    /** 0正常 1沉底（新回复不顶起） */
    @ExcelProperty("沉底") private Integer isSunk;
    /** 0普通 1精华 */
    @ExcelProperty("精华") private Integer isEssence;
    /** 0正常 1锁评 */
    private Integer isLocked;
    private Integer essenceRewarded;
    @ExcelProperty("浏览") private Integer viewCount;
    @ExcelProperty("点赞") private Integer likeCount;
    @ExcelProperty("回复") private Integer commentCount;
    @ExcelProperty("收藏") private Integer favCount;
    private LocalDateTime lastReplyTime;
    /** 0正常 1作者自删 2版主删除 3平台屏蔽 */
    @Dict("gd_forum_post_status") private Integer status;
    private String delReason;

    @TableField(exist = false) @ExcelProperty("专区") private String zoneName;
    @TableField(exist = false) @ExcelProperty("作者") private String authorName;
    @TableField(exist = false) private String authorAvatar;
    @TableField(exist = false) private Integer authorRank;
    @TableField(exist = false) private Integer authorZoneRole;
    @TableField(exist = false) private Boolean liked;
    @TableField(exist = false) private Boolean faved;
}
