package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 掼蛋学堂：规则入门、技巧文章，与认证课程打通 */
@RestController
@RequestMapping("/api/app/school")
@RequiredArgsConstructor
public class AppSchoolController {
    private final GdArticleService articleService;
    private final GdCourseService courseService;
    private final BeanService beanService;

    @Anonymous
    @GetMapping("/articles")
    public R<PageResult<GdArticle>> list(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                         @RequestParam(required = false) Integer category, @RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Long courseId) {
        LambdaQueryWrapper<GdArticle> qw = new LambdaQueryWrapper<GdArticle>().select(GdArticle.class, f -> !"content".equals(f.getColumn()))
                .eq(GdArticle::getStatus, 0).eq(category != null, GdArticle::getCategory, category).eq(courseId != null, GdArticle::getCourseId, courseId)
                .and(keyword != null && !keyword.isBlank(), w -> w.like(GdArticle::getTitle, keyword).or().like(GdArticle::getSummary, keyword))
                .orderByDesc(GdArticle::getRecommend).orderByAsc(GdArticle::getSort).orderByDesc(GdArticle::getId);
        Page<GdArticle> p = articleService.page(new Page<>(pageNum, Math.min(pageSize, 30)), qw);
        java.util.Set<Long> cids = new java.util.HashSet<>();
        p.getRecords().forEach(x -> { if (x.getCourseId() != null) cids.add(x.getCourseId()); });
        if (!cids.isEmpty()) {
            Map<Long, String> names = new java.util.HashMap<>();
            courseService.listByIds(cids).forEach(c -> names.put(c.getId(), c.getName()));
            p.getRecords().forEach(x -> x.setCourseName(names.get(x.getCourseId())));
        }
        return R.ok(PageResult.of(p));
    }

    @Anonymous
    @GetMapping("/articles/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        GdArticle a = articleService.getById(id);
        if (a == null || a.getStatus() != 0) throw new BizException("文章不存在或已下线");
        articleService.update(new LambdaUpdateWrapper<GdArticle>().eq(GdArticle::getId, id).setSql("view_count = IFNULL(view_count,0) + 1"));
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("article", a);
        if (a.getCourseId() != null) {
            GdCourse c = courseService.getById(a.getCourseId());
            if (c != null && c.getStatus() != 3) r.put("course", c);
        }
        r.put("related", articleService.list(new LambdaQueryWrapper<GdArticle>().select(GdArticle::getId, GdArticle::getTitle, GdArticle::getSummary, GdArticle::getCategory, GdArticle::getViewCount)
                .eq(GdArticle::getStatus, 0).eq(GdArticle::getCategory, a.getCategory()).ne(GdArticle::getId, id).orderByDesc(GdArticle::getViewCount).last("limit 3")));
        return R.ok(r);
    }

    /** 读完文章（前端停留并滑到底部后调用），完成“阅读学堂文章”任务 */
    @PostMapping("/articles/{id}/read")
    public R<Map<String, Object>> read(@PathVariable Long id) {
        GdArticle a = articleService.getById(id);
        if (a == null || a.getStatus() != 0) throw new BizException("文章不存在或已下线");
        int got = beanService.complete(SecurityUtils.userId(), "READ", id, a.getTitle());
        return R.ok(got > 0 ? "读完一篇，掼豆 +" + got : "已读完", Map.of("beans", got));
    }
}
