package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_score_record")
public class GdScoreRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String userNickname;
    private Long tournamentId;
    private String tournamentTitle;
    private Integer changePoints;
    private Integer afterPoints;
    private String beforeDan;
    private String afterDan;
    private String reason;
    private String operatorName;
    private LocalDateTime createTime;
}
