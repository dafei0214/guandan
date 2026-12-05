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

/** 牌桌时段预约 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_table_booking")
public class GdTableBooking extends BaseEntity {
    @ExcelProperty("预约单号") private String bookingNo;
    @ExcelProperty("基地ID") private Long baseId;
    @ExcelProperty("牌桌ID") private Long tableId;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("约局ID") private Long matchId;
    @ExcelProperty("预约日期") private LocalDate bookDate;
    @ExcelProperty("时段") private String slot;
    @QueryType(QueryType.Type.IGNORE) private LocalDateTime startTime;
    @QueryType(QueryType.Type.IGNORE) private LocalDateTime endTime;
    @ExcelProperty("人数") private Integer people;
    @ExcelProperty("联系电话") private String phone;
    @Dict("gd_booking_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("到店时间") private LocalDateTime checkinTime;
    @ExcelProperty("核销人") private String checkinBy;
    private Long verifyRecordId;
    @ExcelProperty("取消原因") private String cancelReason;
    @ExcelProperty("备注") private String remark;
    @Dict("gd_fee_mode") @ExcelProperty(value = "台费方式", converter = DictConverter.class) private Integer feeMode;
    @ExcelProperty("计费数量") private BigDecimal feeQty;
    @ExcelProperty("台费金额") private BigDecimal feeAmount;
    @Dict("gd_fee_status") @ExcelProperty(value = "台费状态", converter = DictConverter.class) private Integer feeStatus;
    @Dict("gd_pay_channel") @ExcelProperty(value = "台费渠道", converter = DictConverter.class) private Integer feeChannel;
    @ExcelProperty("台费支付时间") private LocalDateTime feeTime;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
    @TableField(exist = false) @ExcelProperty("牌桌") private String tableName;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) private String matchTitle;
}
