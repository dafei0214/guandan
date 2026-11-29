package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_course")
public class GdCourse {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String category;
    private String instructor;
    private Long baseId;
    private String baseName;
    private String coverUrl;
    private LocalDateTime scheduleTime;
    private Integer lessonHours;
    private Integer maxStudents;
    private Integer currentStudents;
    private String summary;
    private Integer status; // 1招生中 2授课中 3已结课
    @TableLogic
    private Integer deleted;
    private LocalDateTime createTime;

    @TableField(exist = false)
    private Boolean signedUp;
}
