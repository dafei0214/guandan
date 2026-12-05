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

/** 局后互评 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_match_review")
public class GdMatchReview extends BaseEntity {
    @ExcelProperty("约局ID") private Long matchId;
    @ExcelProperty("评价人ID") private Long reviewerId;
    @ExcelProperty("被评价人ID") private Long targetId;
    @ExcelProperty("守时") private Integer punctual;
    @ExcelProperty("牌品") private Integer manner;
    @ExcelProperty("牌技") private Integer skill;
    @QueryType(QueryType.Type.LIKE) @ExcelProperty("标签") private String tags;
    @QueryType(QueryType.Type.LIKE) @ExcelProperty("评价内容") private String content;
    @Dict("gd_review_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @TableField(exist = false) @ExcelProperty("评价人") private String reviewerName;
    @TableField(exist = false) @ExcelProperty("被评价人") private String targetName;
    @TableField(exist = false) @ExcelProperty("约局标题") private String matchTitle;
}
