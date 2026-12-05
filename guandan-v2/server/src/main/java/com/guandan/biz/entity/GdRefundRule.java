package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 可配置预收款退款规则模板（小程序提审与消保合规） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_refund_rule")
public class GdRefundRule extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("业务编码") private String bizType;
    @ExcelProperty("业务名称") private String bizName;
    @ExcelProperty("免费退时限(小时)") private Integer freeHoursBefore;
    @ExcelProperty("部分退截止(小时)") private Integer partialHoursBefore;
    @ExcelProperty("部分退比例(%)") private Integer partialRate;
    @ExcelProperty("到账时效") private String arrivalDesc;
    @ExcelProperty("掼豆处理说明") private String beanRevertTip;
    @ExcelProperty("收银台摘要") private String summaryLine;
    @ExcelProperty("完整条款") private String ruleText;
    @ExcelProperty("排序") private Integer sort;
    @QueryType(QueryType.Type.EQ) @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
}
