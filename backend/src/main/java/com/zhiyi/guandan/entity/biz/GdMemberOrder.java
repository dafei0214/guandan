package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("gd_member_order")
public class GdMemberOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long userId;
    private String userNickname;
    private String cardType; // CARD_211 / CARD_985
    private String cardName;
    private BigDecimal amount;
    private Integer grantTimesPerBase;
    private Integer payStatus;
    private String payChannel;
    private LocalDateTime payTime;
    private String remark;
    private LocalDateTime createTime;
}
