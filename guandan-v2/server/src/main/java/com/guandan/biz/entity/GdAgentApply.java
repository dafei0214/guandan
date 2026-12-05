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

import java.time.LocalDateTime;

/** 代理入驻申请 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_agent_apply")
public class GdAgentApply extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("联系人") private String realName;
    @ExcelProperty("联系电话") private String phone;
    @Dict("gd_agent_level") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "申请层级", converter = DictConverter.class) private Integer applyLevel;
    @ExcelProperty("省份") private String province;
    @ExcelProperty("申请城市") private String city;
    @ExcelProperty("申请区县") private String district;
    @QueryType(QueryType.Type.EQ) private Long parentAgentId;
    @ExcelProperty("意向说明") private String intro;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("一级审核") private Integer l1Status;
    private String l1Remark;
    @Dict("gd_audit_status") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "平台审核", converter = DictConverter.class) private Integer auditStatus;
    @ExcelProperty("审核意见") private String auditRemark;
    @ExcelProperty("审核人") private String auditBy;
    @ExcelProperty("审核时间") private LocalDateTime auditTime;

    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("挂靠一级代理") private String parentName;
}
