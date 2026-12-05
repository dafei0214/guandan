package com.guandan.biz.entity;

import com.alibaba.excel.annotation.ExcelIgnoreUnannotated;
import com.alibaba.excel.annotation.ExcelProperty;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.guandan.common.annotation.Dict;
import com.guandan.common.annotation.QueryType;
import com.guandan.common.core.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@ExcelIgnoreUnannotated
@TableName("gd_im_msg")
public class GdImMsg extends BaseEntity {
    private Long convId;
    private Long msgSeq;
    private String clientMsgId;
    private Long senderId;
    /** 1文本 2图片 4业务卡片 5系统提示 */
    private Integer msgType;
    @QueryType(QueryType.Type.LIKE) @ExcelProperty("消息内容") private String content;
    @QueryType(QueryType.Type.IGNORE) private String extraJson;
    private Long replyMsgId;
    /** 0正常 1已撤回 2系统屏蔽 */
    @Dict("gd_im_msg_status") private Integer status;
    @TableField(exist = false) @ExcelProperty("发送人") private String senderName;
    @TableField(exist = false) private String senderAvatar;
    @TableField(exist = false) private Integer senderRank;
}
