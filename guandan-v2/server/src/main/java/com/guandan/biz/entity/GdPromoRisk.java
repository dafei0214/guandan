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

/** 推广风控命中记录 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_promo_risk")
public class GdPromoRisk extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("会员ID") private Long memberId;
    @Dict("gd_promo_risk_code") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "规则编码", converter = DictConverter.class) private String ruleCode;
    @ExcelProperty("命中详情") private String detail;
    @Dict("gd_promo_risk_handled") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "处理状态", converter = DictConverter.class) private Integer handled;
    @ExcelProperty("处置备注") private String remark;

    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
