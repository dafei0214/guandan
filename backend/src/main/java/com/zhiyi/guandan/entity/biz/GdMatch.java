package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("gd_match")
public class GdMatch {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private Long baseId;
    private String baseName;
    private Long creatorId;
    private String creatorName;
    private LocalDateTime matchTime;
    private Integer maxPlayers;
    private Integer currentPlayers;
    private Integer minDanLevel;
    private String remark;
    private Integer status; // 0招募中 1已满员 2已结束 3已取消
    private Integer notifySent;
    private String notifyLog;
    private String shareCode;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private List<GdMatchSignup> participants;
    @TableField(exist = false)
    private Boolean joined;
}
