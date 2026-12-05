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

/** 会员持卡 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_member_card")
public class GdMemberCard extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("卡号") private String cardNo;
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("卡类型ID") private Long cardTypeId;
    @ExcelProperty("卡名称") private String cardName;
    @ExcelProperty("适用基地ID") private Long baseId;
    @ExcelProperty("总次数") private Integer totalTimes;
    @ExcelProperty("剩余次数") private Integer remainTimes;
    /** 1=有效期内不限次（自带茶，核销不扣减剩余次数） */
    private Integer unlimitedFlag;
    @ExcelProperty("到期时间") private LocalDateTime expireTime;
    @Dict("gd_card_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    private Long orderId;
    /** 续费提醒：已发送次数不足提醒 / 已发送到期提醒 */
    @Dict("sys_yes_no") @ExcelProperty(value = "已提醒次数不足", converter = DictConverter.class) private Integer remindLow;
    @Dict("sys_yes_no") @ExcelProperty(value = "已提醒即将到期", converter = DictConverter.class) private Integer remindExpire;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
}
