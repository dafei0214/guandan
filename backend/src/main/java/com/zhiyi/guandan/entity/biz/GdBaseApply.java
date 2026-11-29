package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("gd_base_apply")
public class GdBaseApply {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long applyUserId;
    private String applyUserName;
    private String baseName;
    private String city;
    private String address;
    private BigDecimal longitude;
    private BigDecimal latitude;
    private String contactName;
    private String contactPhone;
    private Integer tableCount;
    private String licenseUrl;
    private String intro;
    private Integer auditStatus; // 0待审 1通过 2驳回
    private String auditRemark;
    private String auditBy;
    private LocalDateTime auditTime;
    private LocalDateTime createTime;
}
