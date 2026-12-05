package com.guandan.biz.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper = true)
@TableName("gd_store_assessment")
public class GdStoreAssessment extends BaseEntity {
    private String period;
    private Long baseId;
    private String baseName;
    private BigDecimal matchFillRate;
    private BigDecimal repurchaseRate;
    private BigDecimal complaintRate;
    private BigDecimal onlineSettleRate;
    private Integer passed;
    private Integer consecFailMonths;
    private Integer actionLevel;
    private String failReasons;
}
