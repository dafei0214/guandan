package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_coupon")
public class GdCoupon {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String couponCode;
    private String couponName;
    private String couponType;
    private Long userId;
    private String userNickname;
    private String applicableBase;
    private Integer status; // 0未使用 1已核销 2已过期
    private LocalDateTime expireTime;
    private LocalDateTime usedTime;
    private String sourceDesc;
    private LocalDateTime createTime;
}
