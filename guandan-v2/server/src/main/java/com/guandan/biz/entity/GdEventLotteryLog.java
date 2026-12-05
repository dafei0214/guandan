package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 赛事现场抽奖中奖记录 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_event_lottery_log")
public class GdEventLotteryLog extends BaseEntity {
    private Long eventId;
    private Long itemId;
    private String itemTitle;
    private String prizeName;
    private Long memberId;
    private String winnerName;
    private String winnerPhone;
    private String winnerRole;
    private String unitName;
}
