package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("gd_base")
public class GdBase {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String baseName;
    private String city;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String contactName;
    private String contactPhone;
    private Integer tableCount;
    private String openHours;
    private String coverUrl;
    private Integer defaultFreeTimes;
    private Integer recommendFlag;
    private BigDecimal rating;
    private String intro;
    private Integer status;
    @TableLogic
    private Integer deleted;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    @TableField(exist = false)
    private Integer myRemainingTimes;
}
