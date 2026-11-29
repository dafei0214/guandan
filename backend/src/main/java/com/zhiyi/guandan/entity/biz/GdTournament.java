package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("gd_tournament")
public class GdTournament {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String seasonName;
    private Long baseId;
    private String baseName;
    private String coverUrl;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private Integer maxParticipants;
    private Integer currentParticipants;
    private Integer rewardPoints;
    private String danPromotionRule;
    private String description;
    private Integer status; // 0筹备中 1报名中 2进行中 3已结束
    @TableLogic
    private Integer deleted;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private Boolean signedUp;
    @TableField(exist = false)
    private List<GdTournamentSignup> signups;
}
