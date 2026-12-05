package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 推广渠道码 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_promo_channel")
public class GdPromoChannel extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("渠道码") private String code;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("归属会员ID") private Long ownerMemberId;
    @ExcelProperty("渠道名称") private String name;
    @ExcelProperty("落地场景") private String scene;
    private Long targetId;
    @ExcelProperty("打开数") private Integer visitCount;
    @ExcelProperty("注册数") private Integer regCount;
    @ExcelProperty("首单数") private Integer orderCount;
    @QueryType(QueryType.Type.EQ) private Integer status;
    private String remark;
}
