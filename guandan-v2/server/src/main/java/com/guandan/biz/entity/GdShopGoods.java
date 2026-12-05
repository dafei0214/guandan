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

/** 供应商城：商品（平台自营） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_shop_goods")
public class GdShopGoods extends BaseEntity {
    @ExcelProperty("分类ID") private Long categoryId;
    @ExcelProperty("商品名称") private String name;
    @ExcelProperty("卖点") private String subtitle;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @QueryType(QueryType.Type.IGNORE) private String images;
    @ExcelProperty("售价(起)") private BigDecimal price;
    @ExcelProperty("划线价") private BigDecimal originPrice;
    @ExcelProperty("总库存") private Integer stock;
    @ExcelProperty("已售") private Integer soldCount;
    @ExcelProperty("单位") private String unit;
    @Dict("gd_shop_tag") @ExcelProperty(value = "标签", converter = DictConverter.class) private Integer tag;
    @ExcelProperty("推荐") private Integer recommend;
    @Dict("gd_shop_fulfill") @ExcelProperty(value = "履约类型", converter = DictConverter.class) private Integer fulfillType;
    @ExcelProperty("可抵掼豆") private Integer beanPrice;
    @QueryType(QueryType.Type.IGNORE) private String detail;
    @ExcelProperty("排序") private Integer sort;
    @Dict("gd_shop_goods_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("分类") private String categoryName;
    @TableField(exist = false) private List<GdShopSku> skus;
}
