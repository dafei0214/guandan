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

/** 消息通知 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_message")
public class GdMessage extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @Dict("gd_msg_type") @ExcelProperty(value = "消息类型", converter = DictConverter.class) private Integer msgType;
    @ExcelProperty("标题") private String title;
    @ExcelProperty("内容") private String content;
    private Long bizId;
    @Dict("sys_yes_no") @ExcelProperty(value = "已读", converter = DictConverter.class) private Integer readFlag;
    @Dict("gd_wx_status") @ExcelProperty(value = "订阅消息推送", converter = DictConverter.class) private Integer wxStatus;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
