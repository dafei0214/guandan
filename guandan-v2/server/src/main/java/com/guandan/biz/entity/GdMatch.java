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

/** 约局 */
@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_match")
public class GdMatch extends BaseEntity {
    @ExcelProperty("约局标题") private String title;
    @ExcelProperty("基地ID") private Long baseId;
    @ExcelProperty("开局时间") private LocalDateTime startTime;
    @ExcelProperty("预计时长(小时)") private Integer duration;
    @ExcelProperty("人数上限") private Integer maxPlayers;
    @ExcelProperty("已报名人数") private Integer joinedCount;
    @Dict("gd_rank_level") @ExcelProperty(value = "段位要求", converter = DictConverter.class) private Integer levelLimit;
    @ExcelProperty("约局说明") private String description;
    @ExcelProperty("发起人ID") private Long creatorId;
    @Dict("gd_match_status") @ExcelProperty(value = "状态", converter = DictConverter.class) private Integer status;
    @Dict("sys_yes_no") @ExcelProperty(value = "已发满员通知", converter = DictConverter.class) private Integer fullNotified;
    /** v3.2 BP§6.3/§7.5：约局场景(1熟人/2拼桌/3饭闲)、费用方式(1AA/2请客/3会员抵扣)、GB-GP等级区间、最低成局 */
    @Dict("gd_match_scene") private Integer matchScene;
    @Dict("gd_fee_split_mode") private Integer feeSplitMode;
    private Integer minRank;
    private Integer maxRank;
    private Integer minPlayers;
    private Integer autoCancelHours;
    private Integer recapSent;
    @TableField(exist = false) @ExcelProperty("基地名称") private String baseName;
    @TableField(exist = false) @ExcelProperty("发起人") private String creatorName;
    @TableField(exist = false) private Boolean joined;
    /** 发起/报名时是否授权满员订阅消息（仅入参） */
    @TableField(exist = false) private Integer subscribe;
    /** 后台详情：报名成员与订阅、推送状态 */
    @TableField(exist = false) private java.util.List<java.util.Map<String, Object>> playerDetails;
    @TableField(exist = false) private java.util.List<GdMember> players;
    /** 已锁定的牌桌预约 */
    @TableField(exist = false) private GdTableBooking booking;
    /** 推荐：距离(km)、推荐理由、推荐分 */
    @TableField(exist = false) private Double distance;
    @TableField(exist = false) private java.util.List<String> reasons;
    @TableField(exist = false) private Integer recommendScore;
    /** 成员战绩 memberId -> 0 未登记 1 胜 2 负 3 平 */
    @TableField(exist = false) private java.util.Map<Long, Integer> results;
    /** 当前用户已评价过的成员 */
    @TableField(exist = false) private java.util.List<Long> reviewed;
    /** 成员到场情况 memberId -> 0 未标记 1 已到场 2 未到场 */
    @TableField(exist = false) private java.util.Map<Long, Integer> attendance;
}
