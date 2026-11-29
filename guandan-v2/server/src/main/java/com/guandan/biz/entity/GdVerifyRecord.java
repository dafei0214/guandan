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

/** 核销记录 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_verify_record")
public class GdVerifyRecord extends BaseEntity {
    @ExcelProperty("会员ID") private Long memberId;
    @ExcelProperty("会员卡ID") private Long memberCardId;
    @ExcelProperty("优惠券ID") private Long couponId;
    @ExcelProperty("基地ID") private Long baseId;
    @Dict("gd_verify_type") @ExcelProperty(value = "核销类型", converter = DictConverter.class) private Integer verifyType;
    @Dict("gd_verify_way") @ExcelProperty(value = "核销方式", converter = DictConverter.class) private Integer verifyWay;
    @ExcelProperty("扣减次数") private Integer times;
    @ExcelProperty("操作人") private String operatorName;
    @ExcelProperty("备注") private String remark;
    @Dict("gd_verify_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @ExcelProperty("撤销人") private String revokeBy;
    @ExcelProperty("撤销时间") private LocalDateTime revokeTime;
    @ExcelProperty("撤销原因") private String revokeReason;
    @TableField(exist = false) @ExcelProperty("会员昵称") private String memberName;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
    @TableField(exist = false) @ExcelProperty("卡券名称") private String itemName;
}
