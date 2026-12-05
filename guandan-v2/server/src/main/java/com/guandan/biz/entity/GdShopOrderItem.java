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

/** 供应商城：订单明细 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_shop_order_item")
public class GdShopOrderItem extends BaseEntity {
    private Long orderId;
    private Long goodsId;
    private Long skuId;
    private String goodsName;
    private String specName;
    private String cover;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal amount;
}
