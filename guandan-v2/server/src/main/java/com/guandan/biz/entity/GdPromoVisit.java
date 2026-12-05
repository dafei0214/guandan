package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 推广分享与访问漏斗日志 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_promo_visit")
public class GdPromoVisit extends BaseEntity {
    private String promoCode;
    private String channelCode;
    private String visitorKey;
    private String eventType;
    private String ip;
    private String scene;
    private Long targetId;
}
