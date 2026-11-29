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

/** 邀请记录 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_invite_record")
public class GdInviteRecord extends BaseEntity {
    @ExcelProperty("邀请人ID") private Long inviterId;
    @ExcelProperty("被邀请人ID") private Long inviteeId;
    @Dict("gd_reward_status") @ExcelProperty(value = "奖励状态", converter = DictConverter.class) private Integer rewardStatus;
    @ExcelProperty("说明") private String remark;
    @TableField(exist = false) @ExcelProperty("邀请人") private String inviterName;
    @TableField(exist = false) @ExcelProperty("被邀请人") private String inviteeName;
}
