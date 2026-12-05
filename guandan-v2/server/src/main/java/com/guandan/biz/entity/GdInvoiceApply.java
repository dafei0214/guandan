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
@TableName("gd_invoice_apply")
public class GdInvoiceApply extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("申请单号") private String applyNo;
    @QueryType(QueryType.Type.EQ) private Long memberId;
    @QueryType(QueryType.Type.EQ) private Integer titleType;
    @ExcelProperty("发票抬头") private String invoiceTitle;
    @ExcelProperty("税号") private String taxNo;
    @ExcelProperty("接收邮箱") private String email;
    private String orderNos;
    @ExcelProperty("开票金额") private BigDecimal amount;
    @ExcelProperty("开票内容") private String categoryName;
    @QueryType(QueryType.Type.EQ) @Dict("gd_invoice_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("发票号码") private String invoiceNo;
    private String invoiceUrl;
    @ExcelProperty("处理人") private String auditBy;
    @ExcelProperty("处理时间") private LocalDateTime auditTime;
    @ExcelProperty("备注") private String auditRemark;

    @TableField(exist = false) @ExcelProperty("申请会员") private String memberName;
}
