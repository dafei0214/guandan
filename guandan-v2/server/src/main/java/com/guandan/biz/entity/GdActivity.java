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

/** 营销活动 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_activity")
public class GdActivity extends BaseEntity {
    @ExcelProperty("活动名称") private String name;
    @Dict("gd_activity_type") @ExcelProperty(value = "活动类型", converter = DictConverter.class) private Integer activityType;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @ExcelProperty("会员卡类型ID") private Long cardTypeId;
    @ExcelProperty("成团人数") private Integer groupSize;
    @ExcelProperty("拼团价") private BigDecimal groupPrice;
    @ExcelProperty("成团时限(小时)") private Integer groupHours;
    @ExcelProperty("优惠券模板ID") private Long couponTemplateId;
    @ExcelProperty("每人限领") private Integer perLimit;
    @ExcelProperty("集赞目标") private Integer likeTarget;
    @ExcelProperty("开始时间") private LocalDateTime startTime;
    @ExcelProperty("结束时间") private LocalDateTime endTime;
    @ExcelProperty("参与人次") private Integer joinedCount;
    @ExcelProperty("活动说明") private String description;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) private String cardName;
    @TableField(exist = false) private BigDecimal originPrice;
    @TableField(exist = false) private Integer freeTimes;
    @TableField(exist = false) private Integer validDays;
    @TableField(exist = false) private String couponName;
    @TableField(exist = false) private Integer remainStock;
    @TableField(exist = false) private Integer myClaimed;
    /** 0 未开始 1 进行中 2 已结束 */
    @TableField(exist = false) private Integer phase;
}
