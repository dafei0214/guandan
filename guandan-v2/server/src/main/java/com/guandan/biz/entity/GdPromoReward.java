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
import java.time.LocalDateTime;

/** 推广掼豆奖励明细（仅可兑券，不可提现） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_promo_reward")
public class GdPromoReward extends BaseEntity {
    @Dict("gd_promo_biz_type") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "奖励类型", converter = DictConverter.class) private Integer bizType;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("业务单号") private String orderNo;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("来源会员ID") private Long sourceMemberId;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("受益人ID") private Long beneficiaryId;
    @Dict("gd_promo_role") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "受益角色", converter = DictConverter.class) private Integer roleType;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("规则版本") private String ruleVersion;
    @ExcelProperty("实付金额") private BigDecimal orderAmount;
    @ExcelProperty("奖励掼豆") private Integer beans;
    @Dict("gd_promo_reward_status") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("预计入账") private LocalDateTime settleTime;
    @ExcelProperty("实际入账") private LocalDateTime settledAt;
    @ExcelProperty("冲回原因") private String reverseReason;
    @ExcelProperty("说明") private String remark;

    @TableField(exist = false) @ExcelProperty("来源会员") private String sourceName;
    @TableField(exist = false) @ExcelProperty("受益人") private String beneficiaryName;
}
