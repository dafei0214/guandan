package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_verify_record")
public class GdVerifyRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String verifyCode;
    private Long userId;
    private String userNickname;
    private Long baseId;
    private String baseName;
    private Integer verifyTimes;
    private Integer beforeRemaining;
    private Integer afterRemaining;
    private String verifyType; // SCAN / ADMIN
    private String operatorName;
    private String remark;
    private LocalDateTime createTime;
}
