package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper = true)
@TableName("gd_silver_ticket_log")
public class GdSilverTicketLog extends BaseEntity {
    private Long memberId;
    private BigDecimal changeAmount;
    private BigDecimal afterAmount;
    private String bizType;
    private String bizNo;
    private String remark;
}
