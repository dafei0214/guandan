package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 会员推广归属关系（两级封顶，一人一行） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_promo_relation")
public class GdPromoRelation extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("会员ID") private Long memberId;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("直属推广人ID") private Long promoterId;
    @QueryType(QueryType.Type.EQ) private Long agentL2Id;
    @QueryType(QueryType.Type.EQ) private Long agentL1Id;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("渠道码") private String channelCode;
    @ExcelProperty("绑定时间") private LocalDateTime bindTime;
    @ExcelProperty("锁客到期") private LocalDateTime lockExpire;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("来源") private String bindSource;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("已首单") private Integer firstOrderDone;
    @ExcelProperty("首单时间") private LocalDateTime firstOrderTime;
    @ExcelProperty("备注") private String remark;

    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("直属推广人") private String promoterName;
    @TableField(exist = false) @ExcelProperty("二级代理") private String agentL2Name;
    @TableField(exist = false) @ExcelProperty("一级代理") private String agentL1Name;
    @TableField(exist = false) private String maskedPhone;
}
