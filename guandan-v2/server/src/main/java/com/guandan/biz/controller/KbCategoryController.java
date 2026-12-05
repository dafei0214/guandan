package com.guandan.biz.controller;

import com.guandan.biz.entity.GdKbCategory;
import com.guandan.biz.service.GdKbCategoryService;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 知识库分类管理 */
@RestController
@RequestMapping("/api/admin/gd/kbCategory")
public class KbCategoryController extends BaseCrudController<GdKbCategoryService, GdKbCategory> {
    @Override public String permPrefix() { return "gd:kbCategory"; }
    @Override public String moduleName() { return "知识库分类"; }

    @Override
    protected void beforeSave(GdKbCategory c, boolean isAdd) {
        if (c.getName() == null || c.getName().isBlank()) throw new BizException("分类名称不能为空");
        if (c.getCode() == null || c.getCode().isBlank()) throw new BizException("分类编码不能为空");
        c.setCode(c.getCode().trim().toUpperCase());
        if (c.getSort() == null) c.setSort(0);
        if (c.getStatus() == null) c.setStatus(0);
    }
}
