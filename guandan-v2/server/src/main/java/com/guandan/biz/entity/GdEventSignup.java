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

/** 赛事报名 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_event_signup")
public class GdEventSignup extends BaseEntity {
    @ExcelProperty("赛事ID") private Long eventId;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("参赛队名") private String teamName;
    @ExcelProperty("联系电话") private String phone;
    /** 搭档（队伍赛组队报名） */
    @ExcelProperty("搭档ID") private Long partnerId;
    /** 搭档状态：0 无搭档 1 待确认 2 已确认 3 已拒绝 */
    @Dict("gd_partner_status") @ExcelProperty(value = "搭档状态", converter = DictConverter.class) private Integer partnerStatus;
    @Dict("gd_order_pay_status") @ExcelProperty(value = "缴费状态", converter = DictConverter.class) private Integer payStatus;
    @ExcelProperty("支付订单号") private String paymentOrderNo;
    @Dict("gd_join_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("赛事名称") private String eventName;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("搭档昵称") private String partnerName;
}
