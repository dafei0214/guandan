package com.guandan.system.entity;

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
import java.time.LocalDateTime;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("sys_user")
public class SysUser extends BaseEntity {
    @ExcelProperty("登录账号") private String username;
    @ExcelProperty("用户昵称") private String nickname;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) @QueryType(QueryType.Type.IGNORE) private String password;
    @ExcelProperty("手机号码") private String phone;
    @ExcelProperty("邮箱") private String email;
    @QueryType(QueryType.Type.IGNORE) private String avatar;
    @Dict("sys_user_gender") @ExcelProperty(value = "性别", converter = DictConverter.class) private Integer gender;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("最后登录IP") private String loginIp;
    @ExcelProperty("最后登录时间") private LocalDateTime loginTime;
    @ExcelProperty("所属基地ID") private Long baseId;
    @ExcelProperty("备注") private String remark;
    @TableField(exist = false) private String baseName;
    @TableField(exist = false) private List<Long> roleIds;
    @TableField(exist = false) private String roleNames;
}
