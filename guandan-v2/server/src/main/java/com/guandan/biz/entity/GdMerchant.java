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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 入驻商家 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_merchant")
public class GdMerchant extends BaseEntity {
    @ExcelProperty("商家名称") private String name;
    @Dict("gd_merchant_category") @ExcelProperty(value = "类目", converter = DictConverter.class) private Integer category;
    @Dict("gd_merchant_type") @ExcelProperty(value = "商家类型", converter = DictConverter.class) private Integer merchantType;
    @QueryType(QueryType.Type.IGNORE) private String logo;
    @ExcelProperty("联系人") private String contact;
    @ExcelProperty("联系电话") private String phone;
    @ExcelProperty("城市") private String city;
    @ExcelProperty("地址") private String address;
    @ExcelProperty("合作基地ID") private Long baseId;
    @ExcelProperty("负责人会员ID") private Long ownerId;
    @ExcelProperty("平台抽成(%)") private BigDecimal commissionRate;
    @ExcelProperty("结算账户") private String settleAccount;
    @ExcelProperty("商家介绍") private String intro;
    @QueryType(QueryType.Type.IGNORE) private String licenseImg;
    @Dict("gd_merchant_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("审核意见") private String auditRemark;
    @ExcelProperty("审核时间") private LocalDateTime auditTime;
    @TableField(exist = false) @ExcelProperty("合作基地") private String baseName;
    @TableField(exist = false) @ExcelProperty("负责人") private String ownerName;
    @TableField(exist = false) private Long goodsCount;
}
