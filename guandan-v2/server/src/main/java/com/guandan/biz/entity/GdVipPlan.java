package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;

@Data @EqualsAndHashCode(callSuper = true) @ExcelIgnoreUnannotated
@TableName("gd_vip_plan")
public class GdVipPlan extends BaseEntity {
    @QueryType(QueryType.Type.EQ) @ExcelProperty("档位编码") private String planCode;
    @ExcelProperty("档位名称") private String planName;
    @ExcelProperty("档位序号") private Integer tierLevel;
    @ExcelProperty("年费(元)") private BigDecimal annualPrice;
    @ExcelProperty("有效天数") private Integer validDays;
    @ExcelProperty("赛事折扣(%)") private Integer eventDiscount;
    @ExcelProperty("包间折扣(%)") private Integer roomDiscount;
    @ExcelProperty("商城折扣(%)") private Integer shopDiscount;
    @ExcelProperty("月体验券") private Integer monthlyVouchers;
    @ExcelProperty("赠送教练课") private Integer coachLessons;
    private Integer freeEventFlag;
    private Integer crossCityFlag;
    private Integer cityLeaguePass;
    @ExcelProperty("月续费豆数") private Integer beanRenewMonthly;
    private String badgeColor;
    @ExcelProperty("适配人群") private String fitCrowd;
    @ExcelProperty("核心权益") private String benefitsText;
    private Integer sort;
    @QueryType(QueryType.Type.EQ) @Dict("sys_normal_disable") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
}
