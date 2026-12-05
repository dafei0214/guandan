package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @EqualsAndHashCode(callSuper = true)
@TableName("gd_member_vip")
public class GdMemberVip extends BaseEntity {
    private String orderNo;
    private Long memberId;
    private String planCode;
    private String planName;
    private String payMode;
    private BigDecimal payAmount;
    private Integer beansUsed;
    private LocalDateTime startTime;
    private LocalDateTime expireTime;
    private Integer remainVouchers;
    private Integer remainLessons;
    private Integer status;
    private String remark;
}
