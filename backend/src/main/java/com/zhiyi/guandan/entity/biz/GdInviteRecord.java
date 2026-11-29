package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_invite_record")
public class GdInviteRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long inviterId;
    private String inviterName;
    private Long inviteeId;
    private String inviteeName;
    private String inviteCode;
    private Integer rewardStatus;
    private String inviterCouponCode;
    private String inviteeCouponCode;
    private LocalDateTime createTime;
}
