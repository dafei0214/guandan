package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.core.BaseEntity;
import com.guandan.common.excel.DictConverter;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 赛事工作人员与裁判分桌 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_event_worker")
public class GdEventWorker extends BaseEntity {
    @ExcelProperty("赛事ID") private Long eventId;
    private Long memberId;
    @ExcelProperty("姓名") private String name;
    @ExcelProperty("手机号") private String phone;
    @Dict("gd_worker_type") @ExcelProperty(value = "工作类型", converter = DictConverter.class) private Integer workType;
    @ExcelProperty("所在城市") private String city;
    @ExcelProperty("起始桌号") private Integer startTable;
    @ExcelProperty("结束桌号") private Integer endTable;
    @ExcelProperty("排序") private Integer sort;
    @ExcelProperty("备注") private String remark;
}
