package com.guandan.biz.controller;

import com.guandan.biz.entity.GdKbChunk;
import com.guandan.biz.entity.GdKbDoc;
import com.guandan.biz.service.GdKbChunkService;
import com.guandan.biz.service.GdKbDocService;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

/** 知识库语义切片索引管理 */
@RestController
@RequestMapping("/api/admin/gd/kbChunk")
@RequiredArgsConstructor
public class KbChunkController extends BaseCrudController<GdKbChunkService, GdKbChunk> {
    @Override public String permPrefix() { return "gd:kbChunk"; }
    @Override public String moduleName() { return "知识切片索引"; }
    private final GdKbDocService docService;

    @Override
    protected void fill(List<GdKbChunk> list) {
        if (list == null || list.isEmpty()) return;
        Set<Long> dids = list.stream().map(GdKbChunk::getDocId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (dids.isEmpty()) return;
        Map<Long, String> dm = docService.listByIds(dids).stream()
                .collect(Collectors.toMap(GdKbDoc::getId, GdKbDoc::getTitle, (a, b) -> a));
        list.forEach(c -> c.setDocTitle(dm.getOrDefault(c.getDocId(), "#" + c.getDocId())));
    }

    @Override
    protected void beforeSave(GdKbChunk c, boolean isAdd) {
        if (c.getDocId() == null) throw new BizException("请选择所属文档");
        if (c.getContent() == null || c.getContent().isBlank()) throw new BizException("切片正文不能为空");
        GdKbDoc d = docService.getById(c.getDocId());
        if (d != null && c.getCategoryId() == null) c.setCategoryId(d.getCategoryId());
        if (c.getCategoryId() == null) c.setCategoryId(1L);
        if (c.getRulePack() == null || c.getRulePack().isBlank()) c.setRulePack(d != null ? d.getRulePack() : "COMMON");
        if (c.getSort() == null) c.setSort(0);
        if (c.getStatus() == null) c.setStatus(0);
    }
}
