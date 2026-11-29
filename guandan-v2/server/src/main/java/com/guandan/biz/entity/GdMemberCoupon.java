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

/** 会员优惠券 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_member_coupon")
public class GdMemberCoupon extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("券码") private String couponCode;
    @ExcelProperty("模板ID") private Long templateId;
    @ExcelProperty("券名称") private String couponName;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("抵扣次数") private Integer freeTimes;
    @Dict("gd_coupon_source") @ExcelProperty(value = "获取来源", converter = DictConverter.class) private Integer source;
    @Dict("gd_coupon_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("到期时间") private LocalDateTime expireTime;
    @ExcelProperty("使用时间") private LocalDateTime useTime;
    @ExcelProperty("使用基地ID") private Long useBaseId;
    private Long baseId;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) private String baseName;
}
