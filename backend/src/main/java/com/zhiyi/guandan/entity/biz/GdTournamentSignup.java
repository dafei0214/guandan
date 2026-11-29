package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_tournament_signup")
public class GdTournamentSignup {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tournamentId;
    private Long userId;
    private String userNickname;
    private String userDanName;
    private Integer earnedPoints;
    private Integer rankNo;
    private Integer status;
    private LocalDateTime createTime;
}
