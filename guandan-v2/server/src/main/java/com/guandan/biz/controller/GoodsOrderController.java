package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 商品订单：查询、后台核销、退款 */
@RestController
@RequestMapping("/api/admin/gd/goodsOrder")
@RequiredArgsConstructor
public class GoodsOrderController extends BaseCrudController<GdGoodsOrderService, GdGoodsOrder> {
    @Override public String permPrefix() { return "gd:goodsOrder"; }
    @Override public String moduleName() { return "商品订单"; }
    private final NameHelper nameHelper;
    private final MerchantService merchantService;
    private final GdMerchantService gdMerchantService;

    @Data public static class CodeBody { private String code; private String reason; }
    /** 基地馆长只看在本基地核销的订单（含基地自营套餐） */
    @Override protected String scopeColumn() { return "base_id"; }

    @Override
    protected void fill(List<GdGoodsOrder> l) {
        nameHelper.members(l, GdGoodsOrder::getMemberId, GdGoodsOrder::setMemberName);
        nameHelper.bases(l, GdGoodsOrder::getBaseId, GdGoodsOrder::setBaseName);
        Map<Long, String> names = new HashMap<>();
        for (GdGoodsOrder o : l) o.setMerchantName(names.computeIfAbsent(o.getMerchantId(), k -> { GdMerchant m = gdMerchantService.getById(k); return m == null ? "-" : m.getName(); }));
    }
    @Override protected void beforeSave(GdGoodsOrder e, boolean isAdd) { throw new BizException("商品订单不支持手工新增或修改"); }
    @Override protected void beforeDelete(List<Long> ids) { throw new BizException("商品订单不能删除"); }

    @PutMapping("/verify")
    @Perm("@:verify")
    @Log(title = "商品订单核销", type = Log.BizType.UPDATE)
    public R<GdGoodsOrder> verify(@RequestBody CodeBody b) {
        Long scope = SecurityUtils.scopeBaseId();
        return R.ok("核销成功", merchantService.verify(b.getCode(), null, scope, SecurityUtils.get().getNickname() + (scope == null ? "（平台）" : "（基地）")));
    }

    @PutMapping("/refund/{id}")
    @Perm("@:refund")
    @Log(title = "商品订单退款", type = Log.BizType.UPDATE)
    public R<Void> refund(@PathVariable Long id, @RequestBody CodeBody b) {
        if (b.getReason() == null || b.getReason().isBlank()) throw new BizException("请填写退款原因");
        checkScope(service.getById(id));
        merchantService.refund(id, null, b.getReason());
        return R.okMsg("已退款");
    }
}
