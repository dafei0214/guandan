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

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_org")
public class GdOrg extends BaseEntity {
    @ExcelProperty("组织名称") private String name;
    @Dict("gd_org_type") @ExcelProperty(value = "组织类型", converter = DictConverter.class) private Integer orgType;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @ExcelProperty("所在城市") private String city;
    @ExcelProperty("总部地址") private String address;
    @ExcelProperty("负责人") private String contact;
    @ExcelProperty("联系电话") private String phone;
    @ExcelProperty("负责人会员ID") private Long ownerMemberId;
    @ExcelProperty("组织简介") private String intro;
    @ExcelProperty("成员数") private Integer memberCount;
    @ExcelProperty("评级") private String ratingGrade;
    @QueryType(QueryType.Type.IGNORE) private String benefitConfig;
    @Dict("gd_audit_status") @ExcelProperty(value = "审核状态", converter = DictConverter.class) private Integer auditStatus;
    @ExcelProperty("审核意见") private String auditRemark;
    @ExcelProperty("审核时间") private LocalDateTime auditTime;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) private String ownerName;
    @TableField(exist = false) private Integer baseCount;
    @TableField(exist = false) private Boolean joined;
}
