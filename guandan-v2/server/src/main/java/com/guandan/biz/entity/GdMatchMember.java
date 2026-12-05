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

/** 约局报名 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_match_member")
public class GdMatchMember extends BaseEntity {
    @ExcelProperty("约局ID") private Long matchId;
    @ExcelProperty("会员ID") private Long memberId;
    @Dict("gd_join_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    /** 是否授权接收“人满成局”微信订阅消息 */
    @Dict("sys_yes_no") @ExcelProperty(value = "订阅满员通知", converter = DictConverter.class) private Integer subscribe;
    /** 到场情况：0 未标记 1 已到场 2 未到场（爽约） */
    @Dict("gd_attend_status") @ExcelProperty(value = "到场情况", converter = DictConverter.class) private Integer attend;
    /** 战绩：0 未登记 1 胜 2 负 3 平 */
    @Dict("gd_match_result") @ExcelProperty(value = "战绩", converter = DictConverter.class) private Integer result;
    @ExcelProperty("战绩积分") private Integer resultPoints;
    @TableField(exist = false) @ExcelProperty("约局标题") private String matchTitle;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
}
