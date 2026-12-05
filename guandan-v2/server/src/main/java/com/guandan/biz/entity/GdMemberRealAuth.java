package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/** 会员实名认证与未成年人核验台账（绝不落身份证号明文） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_member_real_auth")
public class GdMemberRealAuth extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("真实姓名") private String realName;
    @ExcelProperty("脱敏身份证") private String idCardMask;
    @JsonIgnore @QueryType(QueryType.Type.IGNORE) private String idCardHash;
    @ExcelProperty("出生日期") private String birthDate;
    @ExcelProperty("出生年份") private Integer birthYear;
    @ExcelProperty("提交时周岁") private Integer ageAtSubmit;
    @QueryType(QueryType.Type.EQ) @Dict("gd_minor_level") @ExcelProperty(value = "未成年人分级", converter = DictConverter.class) private Integer minorLevel;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("核验渠道") private String authChannel;
    @QueryType(QueryType.Type.EQ) @Dict("gd_real_auth_status") @ExcelProperty(value = "审核状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("审核备注") private String auditRemark;
    @ExcelProperty("审核人") private String auditBy;
    @ExcelProperty("审核时间") private LocalDateTime auditTime;
    @ExcelProperty("发放掼豆") private Integer rewardBeans;

    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("手机号") private String memberPhone;
}
