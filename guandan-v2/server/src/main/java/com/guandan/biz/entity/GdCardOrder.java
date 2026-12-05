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

/** 开卡订单 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_card_order")
public class GdCardOrder extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("订单号") private String orderNo;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("卡类型ID") private Long cardTypeId;
    @ExcelProperty("卡名称") private String cardName;
    @ExcelProperty("适用基地ID") private Long baseId;
    @ExcelProperty("订单金额(元)") private BigDecimal amount;
    @Dict("gd_pay_status") @ExcelProperty(value = "支付状态", converter = DictConverter.class) private Integer payStatus;
    @Dict("gd_pay_channel") @ExcelProperty(value = "支付渠道", converter = DictConverter.class) private Integer payChannel;
    @ExcelProperty("支付时间") private LocalDateTime payTime;
    @ExcelProperty("支付流水号") private String transactionNo;
    @ExcelProperty("备注") private String remark;
    @ExcelProperty("拼团活动ID") private Long activityId;
    @ExcelProperty("拼团团队ID") private Long teamId;
    /** 后台开卡时是否同时确认线下收款并立即发卡 */
    @TableField(exist = false) private Boolean confirmPaid;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
}
