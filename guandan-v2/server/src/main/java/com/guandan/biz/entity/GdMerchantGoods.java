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
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 商家商品 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_merchant_goods")
public class GdMerchantGoods extends BaseEntity {
    @ExcelProperty("商家ID") private Long merchantId;
    @ExcelProperty("商品名称") private String name;
    @Dict("gd_item_category") @ExcelProperty(value = "商品分类", converter = DictConverter.class) private Integer category;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @ExcelProperty("售价") private BigDecimal price;
    @ExcelProperty("原价") private BigDecimal originPrice;
    @ExcelProperty("库存") private Integer stock;
    @ExcelProperty("已售") private Integer soldCount;
    @ExcelProperty("有效天数") private Integer validDays;
    @ExcelProperty("商品说明") private String description;
    @Dict("gd_audit_status") @ExcelProperty(value = "审核状态", converter = DictConverter.class) private Integer auditStatus;
    @ExcelProperty("审核意见") private String auditRemark;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") @ExcelProperty(value = "上架状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("商家") private String merchantName;
}
