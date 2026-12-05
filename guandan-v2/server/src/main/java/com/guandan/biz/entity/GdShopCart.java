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

/** 供应商城：购物车 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_shop_cart")
public class GdShopCart extends BaseEntity {
    private Long memberId;
    private Long goodsId;
    private Long skuId;
    private Integer quantity;
    private Integer checked;
    @TableField(exist = false) private String goodsName;
    @TableField(exist = false) private String cover;
    @TableField(exist = false) private String specName;
    @TableField(exist = false) private BigDecimal price;
    @TableField(exist = false) private Integer stock;
    @TableField(exist = false) private Boolean valid;
}
