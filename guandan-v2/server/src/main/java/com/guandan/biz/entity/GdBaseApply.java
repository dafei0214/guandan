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

/** 基地入驻申请 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_base_apply")
public class GdBaseApply extends BaseEntity {
    @ExcelProperty("申请会员ID") private Long memberId;
    @ExcelProperty("基地名称") private String baseName;
    @ExcelProperty("联系人") private String contact;
    @ExcelProperty("联系电话") private String phone;
    @ExcelProperty("所在城市") private String city;
    @ExcelProperty("详细地址") private String address;
    @ExcelProperty("经度") private BigDecimal longitude;
    @ExcelProperty("纬度") private BigDecimal latitude;
    @ExcelProperty("牌桌数") private Integer tableCount;
    @ExcelProperty("营业时间") private String businessHours;
    @QueryType(QueryType.Type.IGNORE) private String licenseImg;
    @QueryType(QueryType.Type.IGNORE) private String photos;
    @ExcelProperty("基地介绍") private String intro;
    @Dict("gd_audit_status") @ExcelProperty(value = "审核状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("审核意见") private String auditRemark;
    @ExcelProperty("审核人") private String auditBy;
    @ExcelProperty("审核时间") private LocalDateTime auditTime;
    private Long baseId;
    @TableField(exist = false) @ExcelProperty("申请人") private String memberName;
}
