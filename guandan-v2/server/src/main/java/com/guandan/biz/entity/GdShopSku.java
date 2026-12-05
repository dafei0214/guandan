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

/** 供应商城：商品规格 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gd_shop_sku")
public class GdShopSku extends BaseEntity {
    private Long goodsId;
    private String specName;
    private BigDecimal price;
    private Integer stock;
    private Integer soldCount;
    private Integer sort;
}
