package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/** 开幕式与现场投屏赛事资源库 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_event_resource")
public class GdEventResource extends BaseEntity {
    @ExcelProperty("资源名称") private String name;
    /** 1投屏图文 2音频 3视频 4二维码 */
    @ExcelProperty("资源类型") private Integer resType;
    @ExcelProperty("副标题") private String subtitle;
    @QueryType(QueryType.Type.IGNORE) private String content;
    @QueryType(QueryType.Type.IGNORE) private String mediaUrl;
    private String bgTheme;
    @ExcelProperty("排序") private Integer sort;
    @Dict("sys_normal_disable") private Integer status;
}
