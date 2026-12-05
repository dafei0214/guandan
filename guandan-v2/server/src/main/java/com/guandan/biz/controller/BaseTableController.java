package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 基地牌桌 */
@RestController
@RequestMapping("/api/admin/gd/baseTable")
@RequiredArgsConstructor
public class BaseTableController extends BaseCrudController<GdBaseTableService, GdBaseTable> {
    @Override public String permPrefix() { return "gd:baseTable"; }
    @Override public String moduleName() { return "牌桌管理"; }
    private final NameHelper nameHelper;
    private final GdBaseService baseService;

    @Override protected String scopeColumn() { return "base_id"; }

    @Override
    protected void fill(List<GdBaseTable> list) { nameHelper.bases(list, GdBaseTable::getBaseId, GdBaseTable::setBaseName); }

    @Override
    protected void beforeSave(GdBaseTable t, boolean isAdd) {
        Long scope = SecurityUtils.scopeBaseId();
        if (scope != null) t.setBaseId(isAdd ? scope : null);
        if (isAdd) {
            if (t.getBaseId() == null || baseService.getById(t.getBaseId()) == null) throw new BizException("请选择所属基地");
            if (t.getStatus() == null) t.setStatus(0);
            if (t.getCapacity() == null) t.setCapacity(4);
            if (t.getTableType() == null) t.setTableType(1);
        }
        if (t.getTableName() != null && t.getTableName().isBlank()) throw new BizException("请填写牌桌名称");
    }
}
