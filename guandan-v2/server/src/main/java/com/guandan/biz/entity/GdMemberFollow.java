package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.*;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 牌友关注关系（互相关注即为好友） */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_member_follow")
public class GdMemberFollow extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("关注对象ID") private Long followId;
    @TableField(exist = false) @ExcelProperty("会员") private String memberName;
    @TableField(exist = false) @ExcelProperty("关注对象") private String followName;
    @TableField(exist = false) @ExcelProperty("互相关注") private String mutualText;
}
