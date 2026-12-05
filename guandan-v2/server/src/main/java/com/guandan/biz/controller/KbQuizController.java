package com.guandan.biz.controller;

import com.guandan.biz.entity.GdKbCategory;
import com.guandan.biz.entity.GdKbQuiz;
import com.guandan.biz.service.GdKbCategoryService;
import com.guandan.biz.service.GdKbQuizService;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

/** 掼蛋每日一题与科普题库管理 */
@RestController
@RequestMapping("/api/admin/gd/kbQuiz")
@RequiredArgsConstructor
public class KbQuizController extends BaseCrudController<GdKbQuizService, GdKbQuiz> {
    @Override public String permPrefix() { return "gd:kbQuiz"; }
    @Override public String moduleName() { return "科普题库"; }
    private final GdKbCategoryService categoryService;

    @Override
    protected void fill(List<GdKbQuiz> list) {
        if (list == null || list.isEmpty()) return;
        Map<Long, String> cm = categoryService.list().stream()
                .collect(Collectors.toMap(GdKbCategory::getId, GdKbCategory::getName, (a, b) -> a));
        list.forEach(q -> q.setCategoryName(cm.getOrDefault(q.getCategoryId(), "")));
    }

    @Override
    protected void beforeSave(GdKbQuiz q, boolean isAdd) {
        if (q.getQuestion() == null || q.getQuestion().isBlank()) throw new BizException("题干不能为空");
        if (q.getAnswer() == null || !List.of("A", "B", "C", "D").contains(q.getAnswer().trim().toUpperCase())) {
            throw new BizException("正确答案必须为 A/B/C/D");
        }
        q.setAnswer(q.getAnswer().trim().toUpperCase());
        if (q.getCategoryId() == null) q.setCategoryId(1L);
        if (q.getDifficulty() == null) q.setDifficulty(1);
        if (q.getBeanReward() == null || q.getBeanReward() < 0) q.setBeanReward(5);
        if (q.getStatus() == null) q.setStatus(0);
    }
}
