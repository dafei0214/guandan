package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_merchant_item")
public class GdMerchantItem extends BaseEntity {
    @ExcelProperty("所属基地ID") private Long baseId;
    @ExcelProperty("所属组织ID") private Long orgId;
    @ExcelProperty("商品/套餐名") private String name;
    @Dict("gd_item_category") @ExcelProperty(value = "分类", converter = DictConverter.class) private Integer category;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @ExcelProperty("门市原价(元)") private BigDecimal originPrice;
    @ExcelProperty("优惠售价(元)") private BigDecimal salePrice;
    @ExcelProperty("库存") private Integer stock;
    @ExcelProperty("已售") private Integer soldCount;
    @ExcelProperty("有效天数") private Integer validDays;
    @ExcelProperty("套餐说明") private String intro;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("所属基地") private String baseName;
}
