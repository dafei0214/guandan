package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data @EqualsAndHashCode(callSuper = true) @ExcelIgnoreUnannotated
@TableName("gd_table_session")
public class GdTableSession extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("开台单号") private String sessionNo;
    @QueryType(QueryType.Type.EQ) private Long baseId;
    private Long tableId;
    @ExcelProperty("牌桌/包间") private String tableName;
    @QueryType(QueryType.Type.EQ) private Long memberId;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("区域") private String sceneZone;
    @ExcelProperty("人数") private Integer playerCount;
    @ExcelProperty("时价") private BigDecimal hourlyRate;
    @ExcelProperty("时长(分)") private Integer bookedMinutes;
    @ExcelProperty("开台时间") private LocalDateTime startTime;
    @ExcelProperty("结账时间") private LocalDateTime endTime;
    @ExcelProperty("台费") private BigDecimal tableAmount;
    @ExcelProperty("茶水费") private BigDecimal teaAmount;
    private String teaItemsJson;
    @ExcelProperty("最优折减免") private BigDecimal discountAmount;
    @ExcelProperty("折扣来源") private String discountSource;
    @ExcelProperty("应收/实付") private BigDecimal payAmount;
    @ExcelProperty("结算方式") private String payMethod;
    @ExcelProperty("寄存备注") private String lockerNote;
    @QueryType(QueryType.Type.EQ) @Dict("gd_table_sess_st") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    private String remark;

    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
    @TableField(exist = false) @ExcelProperty("开台会员") private String memberName;
}
