package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.*;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 轮播图 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_banner")
public class GdBanner extends BaseEntity {
    @ExcelProperty("标题") private String title;
    @QueryType(QueryType.Type.IGNORE) private String image;
    @Dict("gd_link_type") @ExcelProperty(value = "跳转类型", converter = DictConverter.class) private Integer linkType;
    @ExcelProperty("跳转目标") private String linkValue;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
}
