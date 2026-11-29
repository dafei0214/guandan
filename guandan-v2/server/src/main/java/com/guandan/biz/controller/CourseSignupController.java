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

/** 课程报名 */
@RestController
@RequestMapping("/api/admin/gd/courseSignup")
@RequiredArgsConstructor
public class CourseSignupController extends BaseCrudController<GdCourseSignupService, GdCourseSignup> {
    @Override public String permPrefix() { return "gd:courseSignup"; }
    @Override public String moduleName() { return "课程报名"; }
    private final NameHelper nameHelper;
    private final GdCourseService courseService;

    @Override
    protected void fill(List<GdCourseSignup> list) {
        nameHelper.members(list, GdCourseSignup::getMemberId, GdCourseSignup::setMemberName);
        Map<Long, String> m = new HashMap<>();
        Set<Long> ids = new HashSet<>(); list.forEach(x -> ids.add(x.getCourseId()));
        if (!ids.isEmpty()) courseService.listByIds(ids).forEach(x -> m.put(x.getId(), x.getName()));
        list.forEach(x -> x.setCourseName(m.get(x.getCourseId())));
    }

    @Override
    protected void beforeSave(GdCourseSignup s, boolean isAdd) {
        if (isAdd && service.count(new LambdaQueryWrapper<GdCourseSignup>().eq(GdCourseSignup::getCourseId, s.getCourseId())
                .eq(GdCourseSignup::getMemberId, s.getMemberId()).ne(GdCourseSignup::getStatus, 1)) > 0) throw new BizException("该会员已报名此课程");
        if (isAdd && s.getStatus() == null) s.setStatus(0);
    }

    @Override
    protected void afterSave(GdCourseSignup s, boolean isAdd) { refresh(s.getCourseId() != null ? s.getCourseId() : service.getById(s.getId()).getCourseId()); }

    private void refresh(Long courseId) {
        long n = service.count(new LambdaQueryWrapper<GdCourseSignup>().eq(GdCourseSignup::getCourseId, courseId).ne(GdCourseSignup::getStatus, 1));
        GdCourse c = new GdCourse(); c.setId(courseId); c.setSignupCount((int) n); courseService.updateById(c);
    }
}
