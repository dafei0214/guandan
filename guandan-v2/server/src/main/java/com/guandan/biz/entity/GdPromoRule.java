package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 推广奖励规则版本（币种：掼豆） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_promo_rule")
public class GdPromoRule extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("版本号") private String version;
    @ExcelProperty("规则名称") private String name;
    @ExcelProperty("新人注册(豆)") private Integer newUserBeans;
    @ExcelProperty("会员直推注册(豆)") private Integer memberRegBeans;
    @ExcelProperty("会员直推首单(豆)") private Integer memberFirstBeans;
    @ExcelProperty("会员消费比例(%)") private BigDecimal memberOrderRate;
    @ExcelProperty("代理直推注册(豆)") private Integer agentRegBeans;
    @ExcelProperty("代理直推首单(豆)") private Integer agentFirstBeans;
    @ExcelProperty("代理消费比例(%)") private BigDecimal agentOrderRate;
    @ExcelProperty("区域注册奖励(豆)") private Integer regionRegBeans;
    @ExcelProperty("区域首单奖励(豆)") private Integer regionFirstBeans;
    @ExcelProperty("区域消费比例(%)") private BigDecimal regionOrderRate;
    @ExcelProperty("入账等待(天)") private Integer settleDays;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("状态") private Integer status;
    @ExcelProperty("发布时间") private LocalDateTime publishTime;
    @ExcelProperty("说明") private String remark;
}
