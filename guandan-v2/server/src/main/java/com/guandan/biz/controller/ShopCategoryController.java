package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 供应商城：商品分类 */
@RestController
@RequestMapping("/api/admin/gd/shopCategory")
@RequiredArgsConstructor
public class ShopCategoryController extends BaseCrudController<GdShopCategoryService, GdShopCategory> {
    @Override public String permPrefix() { return "gd:shopCategory"; }
    @Override public String moduleName() { return "商城分类"; }
    private final GdShopGoodsService goodsService;

    @Override protected void fill(List<GdShopCategory> l) {
        for (GdShopCategory c : l) c.setGoodsCount(goodsService.count(new LambdaQueryWrapper<GdShopGoods>().eq(GdShopGoods::getCategoryId, c.getId())));
    }
    @Override protected void beforeSave(GdShopCategory c, boolean isAdd) {
        if (c.getName() == null || c.getName().isBlank()) throw new BizException("请填写分类名称");
        if (service.count(new LambdaQueryWrapper<GdShopCategory>().eq(GdShopCategory::getName, c.getName().trim()).ne(c.getId() != null, GdShopCategory::getId, c.getId())) > 0) throw new BizException("分类名称已存在");
    }
    @Override protected void beforeDelete(List<Long> ids) {
        if (goodsService.count(new LambdaQueryWrapper<GdShopGoods>().in(GdShopGoods::getCategoryId, ids)) > 0) throw new BizException("分类下还有商品，不能删除");
    }
}
