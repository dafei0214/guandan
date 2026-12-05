package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 掼蛋学堂文章 */
@RestController
@RequestMapping("/api/admin/gd/article")
@RequiredArgsConstructor
public class ArticleController extends BaseCrudController<GdArticleService, GdArticle> {
    @Override public String permPrefix() { return "gd:article"; }
    @Override public String moduleName() { return "掼蛋学堂"; }
    private final GdCourseService courseService;
    private final ComplianceService complianceService;

    @Override
    protected void fill(List<GdArticle> list) {
        Set<Long> ids = new HashSet<>();
        list.forEach(x -> { if (x.getCourseId() != null) ids.add(x.getCourseId()); });
        Map<Long, String> m = new HashMap<>();
        if (!ids.isEmpty()) courseService.listByIds(ids).forEach(c -> m.put(c.getId(), c.getName()));
        list.forEach(x -> x.setCourseName(m.get(x.getCourseId())));
    }

    @Override
    protected void beforeSave(GdArticle a, boolean isAdd) {
        complianceService.check(a.getTitle(), a.getSummary(), a.getContent());
        if (a.getCourseId() != null && courseService.getById(a.getCourseId()) == null) throw new BizException("关联课程不存在");
        if (isAdd && a.getViewCount() == null) a.setViewCount(0);
    }
}
