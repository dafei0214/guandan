package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_im_group")
public class GdImGroup extends BaseEntity {
    private Long convId;
    @ExcelProperty("群名称") private String name;
    /** 1自建 2约局 3俱乐部 4赛事 */
    @Dict("gd_im_group_type") @ExcelProperty("类型") private Integer groupType;
    private Long refId;
    private Long ownerId;
    @ExcelProperty("群公告") private String notice;
    private Integer joinMode;
    @ExcelProperty("上限") private Integer maxMembers;
    @ExcelProperty("成员数") private Integer memberCount;
    private Integer muteAll;
    @ExcelProperty("邀请码") private String inviteCode;
    /** 0正常 1已解散 */
    private Integer status;
    @TableField(exist = false) @ExcelProperty("群主") private String ownerName;
    @TableField(exist = false) private Boolean joined;
    @TableField(exist = false) private Integer myRole;
}
