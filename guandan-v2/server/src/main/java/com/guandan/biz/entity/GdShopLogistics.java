package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.*;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 供应商城：物流轨迹 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_shop_logistics")
public class GdShopLogistics extends BaseEntity {
    private Long orderId;
    private String content;
    private String location;
    private LocalDateTime traceTime;
}
