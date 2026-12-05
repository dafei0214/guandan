package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_coupon_like")
public class GdCouponLike extends BaseEntity {
    private Long templateId;
    private Long ownerMemberId;
    private String shareCode;
    private Integer likedCount;
    private Integer targetCount;
    private Integer unlocked;
    private String helperIds;
    private String helperNames;
    private LocalDateTime expireTime;
    @TableField(exist = false) private String templateName;
    @TableField(exist = false) private BigDecimal discountAmount;
    @TableField(exist = false) private String ownerName;
    @TableField(exist = false) private String stackGroup;
}
