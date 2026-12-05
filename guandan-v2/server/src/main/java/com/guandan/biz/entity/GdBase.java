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

/** 基地 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_base")
public class GdBase extends BaseEntity {
    @ExcelProperty("基地名称") private String name;
    @QueryType(QueryType.Type.IGNORE) private String cover;
    @QueryType(QueryType.Type.IGNORE) private String images;
    @ExcelProperty("所在城市") private String city;
    @ExcelProperty("详细地址") private String address;
    @ExcelProperty("经度") private BigDecimal longitude;
    @ExcelProperty("纬度") private BigDecimal latitude;
    @ExcelProperty("联系人") private String contact;
    @ExcelProperty("联系电话") private String phone;
    @ExcelProperty("营业时间") private String businessHours;
    @ExcelProperty("牌桌数") private Integer tableCount;
    /** 可预约时段，如 10:00-14:00,14:00-18:00,18:00-22:00；为空时使用参数 gd.booking.slots */
    @ExcelProperty("预约时段") private String bookingSlots;
    @Dict("gd_fee_mode") @ExcelProperty(value = "台费方式", converter = DictConverter.class) private Integer feeMode;
    @ExcelProperty("按局台费") private BigDecimal gamePrice;
    @ExcelProperty("基地介绍") private String intro;
    @ExcelProperty("负责人会员ID") private Long ownerId;
    @ExcelProperty("所属组织ID") private Long orgId;
    @Dict("gd_base_status") @ExcelProperty(value = "营业状态", converter = DictConverter.class) private Integer status;
    @Dict("sys_yes_no") @ExcelProperty(value = "首页推荐", converter = DictConverter.class) private Integer recommend;
    @Dict("gd_base_source") @ExcelProperty(value = "来源", converter = DictConverter.class) private Integer source;
    @ExcelProperty("排序") private Integer sort;
    @TableField(exist = false) private String ownerName;
    @TableField(exist = false) private String orgName;
    @TableField(exist = false) private Double distance;
}
