package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_match_signup")
public class GdMatchSignup {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long matchId;
    private Long userId;
    private String userNickname;
    private String userDanName;
    private Integer subscribeNotify;
    private Integer notifiedFlag;
    private LocalDateTime createTime;
}
