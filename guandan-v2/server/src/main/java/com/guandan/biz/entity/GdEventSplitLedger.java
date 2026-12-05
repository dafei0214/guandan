package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @EqualsAndHashCode(callSuper = true) @ExcelIgnoreUnannotated
@TableName("gd_event_split_ledger")
public class GdEventSplitLedger extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("来源单号") private String orderNo;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("赛事ID") private Long eventId;
    @ExcelProperty("赛事名称") private String eventName;
    @QueryType(QueryType.Type.EQ) private Long memberId;
    @ExcelProperty("实付总额") private BigDecimal grossAmount;
    @ExcelProperty("折合掼豆") private Integer grossBeans;
    @ExcelProperty("名次奖池(25%)") private BigDecimal poolAmount;
    @ExcelProperty("渠道俱乐部(25%)") private BigDecimal channelAmount;
    @ExcelProperty("平台留存(25%)") private BigDecimal platformAmount;
    @ExcelProperty("赛事运营(25%)") private BigDecimal opsAmount;
    @QueryType(QueryType.Type.EQ) private Integer poolSettled;
    @QueryType(QueryType.Type.EQ) private Integer status;
    @ExcelProperty("发放人") private String settledBy;
    @ExcelProperty("发放时间") private LocalDateTime settledTime;
    @ExcelProperty("备注") private String remark;

    @TableField(exist = false) @ExcelProperty("选手昵称") private String memberName;
}
