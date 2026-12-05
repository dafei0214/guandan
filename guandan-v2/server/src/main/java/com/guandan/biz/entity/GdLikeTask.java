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

/** 集赞任务 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_like_task")
public class GdLikeTask extends BaseEntity {
    @ExcelProperty("活动ID") private Long activityId;
    @ExcelProperty("发起会员ID") private Long memberId;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("助力码") private String shareCode;
    @ExcelProperty("目标赞数") private Integer target;
    @ExcelProperty("已获赞") private Integer likedCount;
    @Dict("gd_like_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("截止时间") private LocalDateTime expireTime;
    @ExcelProperty("解锁时间") private LocalDateTime unlockTime;
    @ExcelProperty("获得券ID") private Long couponId;
    @TableField(exist = false) @ExcelProperty("发起人") private String memberName;
    @TableField(exist = false) @ExcelProperty("活动") private String activityName;
    @TableField(exist = false) private java.util.List<java.util.Map<String, Object>> likers;
}
