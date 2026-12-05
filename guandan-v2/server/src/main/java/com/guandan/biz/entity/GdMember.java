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

/** 会员用户 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_member")
public class GdMember extends BaseEntity {
    @ExcelProperty("昵称") private String nickname;
    @QueryType(QueryType.Type.IGNORE) private String avatar;
    @ExcelProperty("手机号") private String phone;
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) @QueryType(QueryType.Type.IGNORE) private String password;
    @ExcelProperty("真实姓名") private String realName;
    @Dict("sys_user_gender") @ExcelProperty(value = "性别", converter = DictConverter.class) private Integer gender;
    @ExcelProperty("所在城市") private String city;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("邀请码") private String inviteCode;
    @ExcelProperty("邀请人ID") private Long inviterId;
    @Dict("gd_rank_level") @ExcelProperty(value = "段位", converter = DictConverter.class) private Integer rankLevel;
    @ExcelProperty("积分") private Integer points;
    @ExcelProperty("参赛次数") private Integer matchCount;
    @ExcelProperty("信用分") private Integer creditScore;
    @ExcelProperty("掼豆") private Integer beans;
    @ExcelProperty("储值余额") private BigDecimal balance;
    @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("最后登录时间") private LocalDateTime lastLoginTime;
    @ExcelProperty("备注") private String remark;
    /** 隐私设置位：1 手机号 2 战绩 4 照片 8 基本资料 16 拒收陌生人私信，置位即生效 */
    private Integer privacyFlags;
    @ExcelProperty("注册方式") @com.guandan.common.annotation.Dict("gd_register_type") private Integer registerType;
    @com.fasterxml.jackson.annotation.JsonIgnore @QueryType(QueryType.Type.IGNORE) private String wxOpenid;
    /** v3.1.1 渐进式实名与未成年人保护 */
    @Dict("gd_real_auth_status") private Integer realAuthStatus;
    private String idCardMask;
    private Integer birthYear;
    @Dict("gd_minor_level") private Integer isMinor;
    private LocalDateTime realAuthTime;
    private Integer realAuthRewarded;
    /** GB-GP 18级等级证书编号（兼容 SPX 映射） */
    private String danCode;
    /** v3.2 银票预付余额 & 五档平台VIP */
    private BigDecimal silverBalance;
    private String vipPlanCode;
    private LocalDateTime vipExpireTime;
    @TableField(exist = false) private String inviterName;
    @TableField(exist = false) private Integer cardRemainTimes;
}
