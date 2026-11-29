package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 认证课程 */
@RestController
@RequestMapping("/api/admin/gd/course")
@RequiredArgsConstructor
public class CourseController extends BaseCrudController<GdCourseService, GdCourse> {
    @Override public String permPrefix() { return "gd:course"; }
    @Override public String moduleName() { return "认证课程"; }
    private final NameHelper nameHelper;

    @Override
    protected void fill(List<GdCourse> list) { nameHelper.bases(list, GdCourse::getBaseId, GdCourse::setBaseName); }

    @Override
    protected void beforeSave(GdCourse c, boolean isAdd) {
        if (isAdd) { if (c.getStatus() == null) c.setStatus(0); if (c.getSignupCount() == null) c.setSignupCount(0); if (c.getCapacity() == null) c.setCapacity(30); }
    }
}
