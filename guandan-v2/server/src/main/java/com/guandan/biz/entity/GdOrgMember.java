package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_org_member")
public class GdOrgMember extends BaseEntity {
    @ExcelProperty("组织ID") private Long orgId;
    @ExcelProperty("会员ID") private Long memberId;
    @Dict("gd_org_role") @ExcelProperty(value = "组织角色", converter = DictConverter.class) private Integer orgRole;
    @Dict("gd_org_join_status") @ExcelProperty(value = "加入状态", converter = DictConverter.class) private Integer joinStatus;
    @ExcelProperty("备注") private String remark;
    @TableField(exist = false) @ExcelProperty("组织名称") private String orgName;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) private Integer rankLevel;
    @TableField(exist = false) private Integer points;
}
