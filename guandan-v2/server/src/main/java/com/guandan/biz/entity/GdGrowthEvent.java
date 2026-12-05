package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_growth_event")
public class GdGrowthEvent extends BaseEntity {
    private Long memberId;
    private Integer eventType; // 1段位晋升 2赛事荣誉 3课程结业 4成长里程碑
    private String title;
    private String subtitle;
    private Integer rankLevel;
    private Integer pointsSnapshot;
    private Long bizId;
    private LocalDateTime happenTime;
}
