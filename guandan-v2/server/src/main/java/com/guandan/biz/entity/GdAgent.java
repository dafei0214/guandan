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

/** 两级代理档案（封顶两级，无入门费） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_agent")
public class GdAgent extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("会员ID") private Long memberId;
    @Dict("gd_agent_level") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "代理层级", converter = DictConverter.class) private Integer level;
    @QueryType(QueryType.Type.EQ) private Long parentAgentId;
    @ExcelProperty("省份") private String province;
    @ExcelProperty("城市") private String city;
    @ExcelProperty("区县") private String district;
    @ExcelProperty("区域编码") private String regionCode;
    @Dict("gd_agent_status") @QueryType(QueryType.Type.EQ) @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("开通时间") private LocalDateTime signTime;
    @ExcelProperty("解约时间") private LocalDateTime quitTime;
    @ExcelProperty("备注") private String remark;

    @TableField(exist = false) @ExcelProperty("代理昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("手机号") private String phone;
    @TableField(exist = false) @ExcelProperty("推广码") private String inviteCode;
    @TableField(exist = false) @ExcelProperty("上级代理") private String parentName;
    @TableField(exist = false) @ExcelProperty("名下会员数") private Long teamCount;
    @TableField(exist = false) @ExcelProperty("本月获豆") private Long monthBeans;
    @TableField(exist = false) private Long l2Count;
}
