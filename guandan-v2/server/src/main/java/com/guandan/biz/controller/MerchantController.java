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

/** 入驻商家：维护与审核 */
@RestController
@RequestMapping("/api/admin/gd/merchant")
@RequiredArgsConstructor
public class MerchantController extends BaseCrudController<GdMerchantService, GdMerchant> {
    @Override public String permPrefix() { return "gd:merchant"; }
    @Override public String moduleName() { return "入驻商家"; }
    private final NameHelper nameHelper;
    private final MerchantService merchantService;
    private final GdMerchantGoodsService goodsService;
    private final ComplianceService complianceService;

    @Data public static class AuditBody { private Boolean pass; private String remark; }

    @Override
    protected void fill(List<GdMerchant> l) {
        nameHelper.bases(l, GdMerchant::getBaseId, GdMerchant::setBaseName);
        l.forEach(m -> { if (m.getBaseId() == null) m.setBaseName(null); });
        nameHelper.members(l, GdMerchant::getOwnerId, GdMerchant::setOwnerName);
        for (GdMerchant m : l) m.setGoodsCount(goodsService.count(new LambdaQueryWrapper<GdMerchantGoods>().eq(GdMerchantGoods::getMerchantId, m.getId()).eq(GdMerchantGoods::getStatus, 0).eq(GdMerchantGoods::getAuditStatus, 1)));
    }

    @Override
    protected void beforeSave(GdMerchant m, boolean isAdd) {
        complianceService.check(m.getName(), m.getIntro());
        if (m.getCommissionRate() != null && (m.getCommissionRate().signum() < 0 || m.getCommissionRate().compareTo(BigDecimal.valueOf(100)) > 0)) throw new BizException("抽成比例需在 0-100 之间");
        if (isAdd && m.getStatus() == null) m.setStatus(MerchantService.M_ACTIVE);
    }

    @PutMapping("/audit/{id}")
    @Perm("@:audit")
    @Log(title = "商家入驻审核", type = Log.BizType.AUDIT)
    public R<Void> audit(@PathVariable Long id, @RequestBody AuditBody b) {
        boolean pass = Boolean.TRUE.equals(b.getPass());
        if (!pass && (b.getRemark() == null || b.getRemark().isBlank())) throw new BizException("驳回时请填写原因");
        merchantService.audit(id, pass, b.getRemark());
        return R.okMsg(pass ? "已通过" : "已驳回");
    }
}
