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

/** 商家商品：维护与审核 */
@RestController
@RequestMapping("/api/admin/gd/merchantGoods")
@RequiredArgsConstructor
public class MerchantGoodsController extends BaseCrudController<GdMerchantGoodsService, GdMerchantGoods> {
    @Override public String permPrefix() { return "gd:merchantGoods"; }
    @Override public String moduleName() { return "商家商品"; }
    private final MerchantService merchantService;
    private final GdMerchantService gdMerchantService;
    private final ComplianceService complianceService;

    @Override
    protected void fill(List<GdMerchantGoods> l) {
        Map<Long, String> names = new HashMap<>();
        for (GdMerchantGoods g : l) g.setMerchantName(names.computeIfAbsent(g.getMerchantId(), k -> { GdMerchant m = gdMerchantService.getById(k); return m == null ? "-" : m.getName(); }));
    }

    @Override
    protected void beforeSave(GdMerchantGoods g, boolean isAdd) {
        if (g.getMerchantId() == null || gdMerchantService.getById(g.getMerchantId()) == null) throw new BizException("请选择商家");
        if (g.getPrice() == null || g.getPrice().signum() <= 0) throw new BizException("售价需大于 0");
        complianceService.check(g.getName(), g.getDescription());
        if (isAdd) { if (g.getAuditStatus() == null) g.setAuditStatus(1); g.setSoldCount(0); }
    }

    @PutMapping("/audit/{id}")
    @Perm("@:audit")
    @Log(title = "商品审核", type = Log.BizType.AUDIT)
    public R<Void> audit(@PathVariable Long id, @RequestBody MerchantController.AuditBody b) {
        boolean pass = Boolean.TRUE.equals(b.getPass());
        if (!pass && (b.getRemark() == null || b.getRemark().isBlank())) throw new BizException("驳回时请填写原因");
        merchantService.auditGoods(id, pass, b.getRemark());
        return R.okMsg(pass ? "已通过" : "已驳回");
    }
}
