package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_award")
public class GdAward extends BaseEntity {
    @ExcelProperty("赛事ID") private Long eventId;
    @ExcelProperty("获奖会员ID") private Long memberId;
    @ExcelProperty("队伍名称") private String teamName;
    @ExcelProperty("奖项名称") private String awardTitle;
    @ExcelProperty("名次") private Integer ranking;
    @ExcelProperty("奖励积分") private Integer pointsAwarded;
    @QueryType(QueryType.Type.EQ) @ExcelProperty("证书编号") private String certNo;
    @ExcelProperty("颁发时间") private LocalDateTime issueTime;
    @ExcelProperty("颁奖评语") private String remark;
    @TableField(exist = false) @ExcelProperty("赛事名称") private String eventName;
    @TableField(exist = false) @ExcelProperty("获奖选手") private String memberName;
    @TableField(exist = false) private String baseName;
}
