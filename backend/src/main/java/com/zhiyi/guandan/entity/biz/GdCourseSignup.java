package com.zhiyi.guandan.entity.biz;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("gd_course_signup")
public class GdCourseSignup {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long courseId;
    private Long userId;
    private String userNickname;
    private LocalDateTime createTime;
}
