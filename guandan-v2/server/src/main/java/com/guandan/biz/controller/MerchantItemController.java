package com.guandan.biz.controller;

import com.guandan.biz.entity.GdMerchantItem;
import com.guandan.biz.service.*;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 商家引流商品与场地套餐（支持基地馆长数据范围隔离） */
@RestController
@RequestMapping("/api/admin/gd/merchantItem")
@RequiredArgsConstructor
public class MerchantItemController extends BaseCrudController<GdMerchantItemService, GdMerchantItem> {
    @Override public String permPrefix() { return "gd:merchantItem"; }
    @Override public String moduleName() { return "商家商品套餐"; }
    @Override protected String scopeColumn() { return "base_id"; }
    private final NameHelper nameHelper;

    @Override
    protected void fill(List<GdMerchantItem> list) {
        nameHelper.bases(list, GdMerchantItem::getBaseId, GdMerchantItem::setBaseName);
    }

    @Override
    protected void beforeSave(GdMerchantItem e, boolean isAdd) {
        Long scope = SecurityUtils.scopeBaseId();
        if (scope != null) e.setBaseId(scope);
        if (isAdd) {
            if (e.getSoldCount() == null) e.setSoldCount(0);
            if (e.getValidDays() == null) e.setValidDays(30);
            if (e.getStatus() == null) e.setStatus(0);
        }
    }
}
