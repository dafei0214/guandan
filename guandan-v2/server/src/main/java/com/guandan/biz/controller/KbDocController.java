package com.guandan.biz.controller;

import com.guandan.biz.entity.GdKbCategory;
import com.guandan.biz.entity.GdKbDoc;
import com.guandan.biz.service.GdKbCategoryService;
import com.guandan.biz.service.GdKbDocService;
import com.guandan.biz.service.KbService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/** 权威知识库文档与宣传专题管理 */
@RestController
@RequestMapping("/api/admin/gd/kbDoc")
@RequiredArgsConstructor
public class KbDocController extends BaseCrudController<GdKbDocService, GdKbDoc> {
    @Override public String permPrefix() { return "gd:kbDoc"; }
    @Override public String moduleName() { return "权威知识库"; }
    private final GdKbCategoryService categoryService;
    private final KbService kbService;

    @Override
    protected void fill(List<GdKbDoc> list) {
        if (list == null || list.isEmpty()) return;
        Map<Long, String> cm = categoryService.list().stream()
                .collect(Collectors.toMap(GdKbCategory::getId, GdKbCategory::getName, (a, b) -> a));
        list.forEach(d -> d.setCategoryName(cm.getOrDefault(d.getCategoryId(), "")));
    }

    @Override
    protected void beforeSave(GdKbDoc d, boolean isAdd) {
        if (d.getTitle() == null || d.getTitle().isBlank()) throw new BizException("文档标题不能为空");
        if (d.getCategoryId() == null) throw new BizException("请选择知识分类");
        if (d.getRulePack() == null || d.getRulePack().isBlank()) d.setRulePack("COMMON");
        if (d.getVersion() == null || d.getVersion().isBlank()) d.setVersion("V2026.1");
        if (d.getPublishStatus() == null) d.setPublishStatus(1);
        if (d.getIsFeatured() == null) d.setIsFeatured(0);
        if (d.getIsBanner() == null) d.setIsBanner(0);
        if (d.getSort() == null) d.setSort(10);
        if (isAdd) {
            if (d.getViewCount() == null) d.setViewCount(0);
            if (d.getLikeCount() == null) d.setLikeCount(0);
            if (d.getShareCount() == null) d.setShareCount(0);
            if (d.getChunkCount() == null) d.setChunkCount(0);
        }
    }

    /** 一键按章节/条款重新切片并更新全文索引 */
    @PostMapping("/{id}/reindex")
    @Perm("gd:kbDoc:edit")
    @Log(title = "知识库·一键切片索引", type = Log.BizType.UPDATE)
    public R<Integer> reindex(@PathVariable Long id) {
        int n = kbService.reindexDoc(id);
        return R.ok("已完成切片索引，共生成 " + n + " 条语义知识块", n);
    }
}
