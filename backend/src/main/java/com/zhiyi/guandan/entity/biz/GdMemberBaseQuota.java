package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_member_base_quota")
public class GdMemberBaseQuota {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String userNickname;
    private Long baseId;
    private String baseName;
    private String cardType;
    private Integer totalTimes;
    private Integer usedTimes;
    private Integer remainingTimes;
    private LocalDateTime expireTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
