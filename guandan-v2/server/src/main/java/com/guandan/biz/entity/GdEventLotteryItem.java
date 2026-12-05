package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 赛事现场抽奖奖品池 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_event_lottery_item")
public class GdEventLotteryItem extends BaseEntity {
    private Long eventId;
    private String title;
    private String prizeName;
    private Integer totalQty;
    private Integer drawnQty;
    /** 1已签到选手 2工作人员 3全部 */
    private Integer poolScope;
    private Integer sort;
}
