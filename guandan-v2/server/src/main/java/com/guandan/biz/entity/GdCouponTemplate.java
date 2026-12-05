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

/** 优惠券模板 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_coupon_template")
public class GdCouponTemplate extends BaseEntity {
    @ExcelProperty("券名称") private String name;
    @Dict("gd_coupon_type") @ExcelProperty(value = "券类型", converter = DictConverter.class) private Integer couponType;
    @ExcelProperty("抵扣次数") private Integer freeTimes;
    @ExcelProperty("有效天数") private Integer validDays;
    @Dict("gd_issue_scene") @ExcelProperty(value = "发放场景", converter = DictConverter.class) private Integer issueScene;
    @Dict("gd_coupon_play_type") @ExcelProperty(value = "玩法类型", converter = DictConverter.class) private Integer playType;
    @ExcelProperty("叠加组") private String stackGroup;
    @ExcelProperty("集赞目标数") private Integer likeTarget;
    @ExcelProperty("立减金额(元)") private BigDecimal discountAmount;
    @ExcelProperty("发放总量(-1不限)") private Integer totalCount;
    @ExcelProperty("已发放") private Integer issuedCount;
    @ExcelProperty("适用基地ID(空为通用)") private Long baseId;
    @ExcelProperty("使用说明") private String description;
    @ExcelProperty("掼豆兑换价(0不可兑换)") private Integer beanPrice;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) private String baseName;
}
