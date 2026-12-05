package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 供应商城：商品与规格库存 */
@RestController
@RequestMapping("/api/admin/gd/shopGoods")
@RequiredArgsConstructor
public class ShopGoodsController extends BaseCrudController<GdShopGoodsService, GdShopGoods> {
    @Override public String permPrefix() { return "gd:shopGoods"; }
    @Override public String moduleName() { return "商城商品"; }
    private final ShopService shopService;
    private final ComplianceService complianceService;
    private final GdShopSkuService skuService;

    @Override protected void fill(List<GdShopGoods> l) { shopService.fillGoods(l, true); }

    @Override protected void beforeSave(GdShopGoods g, boolean isAdd) {
        if (g.getCategoryId() == null) throw new BizException("请选择分类");
        complianceService.check(g.getName(), g.getSubtitle(), g.getDetail());
        if (g.getSkus() == null || g.getSkus().isEmpty()) throw new BizException("请至少添加一个规格");
        if (isAdd) { g.setSoldCount(0); if (g.getStatus() == null) g.setStatus(ShopService.G_ON); }
        else g.setSoldCount(null);
        g.setPrice(null); g.setStock(null);
    }

    @Override protected void afterSave(GdShopGoods g, boolean isAdd) { shopService.saveSkus(g, g.getSkus()); }

    @Override protected void beforeDelete(List<Long> ids) {
        skuService.remove(new LambdaQueryWrapper<GdShopSku>().in(GdShopSku::getGoodsId, ids));
    }
}
