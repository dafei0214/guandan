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

/** 陪打预约 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_coach_booking")
public class GdCoachBooking extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("预约单号") private String bookingNo;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("陪打师ID") private Long coachId;
    @Dict("gd_coach_level") @ExcelProperty(value = "等级", converter = DictConverter.class) private Integer level;
    @ExcelProperty("单价(元/小时)") private BigDecimal unitPrice;
    @ExcelProperty("预约日期") private LocalDate bookDate;
    @ExcelProperty("开始时间") private String startTime;
    @ExcelProperty("时长(小时)") private Integer hours;
    @ExcelProperty("陪打区域") private String area;
    @ExcelProperty("地点") private String address;
    @ExcelProperty("联系电话") private String contactPhone;
    @ExcelProperty("金额") private BigDecimal amount;
    @ExcelProperty("平台服务费") private BigDecimal commissionAmount;
    @Dict("gd_pay_channel") @ExcelProperty(value = "支付方式", converter = DictConverter.class) private Integer payChannel;
    @ExcelProperty("支付时间") private LocalDateTime payTime;
    @ExcelProperty("交易流水") private String transactionNo;
    @Dict("gd_coach_booking_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("备注") private String remark;
    @ExcelProperty("取消/拒绝原因") private String cancelReason;
    @ExcelProperty("完成时间") private LocalDateTime finishTime;
    @ExcelProperty("评分") private Integer rating;
    @ExcelProperty("评价") private String review;
    @ExcelProperty("评价时间") private LocalDateTime reviewTime;
    @TableField(exist = false) @ExcelProperty("会员") private String memberName;
    @TableField(exist = false) @ExcelProperty("陪打师") private String coachName;
    @TableField(exist = false) private String coachAvatar;
}
