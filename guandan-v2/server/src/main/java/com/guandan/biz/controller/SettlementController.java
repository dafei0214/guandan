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

/** 商家结算单：生成与确认打款 */
@RestController
@RequestMapping("/api/admin/gd/settlement")
@RequiredArgsConstructor
public class SettlementController extends BaseCrudController<GdSettlementService, GdSettlement> {
    @Override public String permPrefix() { return "gd:settlement"; }
    @Override public String moduleName() { return "结算单"; }
    private final MerchantService merchantService;
    private final GdMerchantService gdMerchantService;

    @Data public static class PayBody { private String remark; }

    @Override
    protected void fill(List<GdSettlement> l) {
        for (GdSettlement s : l) { GdMerchant m = gdMerchantService.getById(s.getMerchantId()); if (m != null) { s.setMerchantName(m.getName()); s.setSettleAccount(m.getSettleAccount()); } }
    }

    /** 新增 = 按月份生成结算单 */
    @Override
    @PostMapping
    @Perm("@:add")
    @Log(title = "生成结算单", type = Log.BizType.INSERT)
    public R<GdSettlement> add(@RequestBody GdSettlement b) {
        int n = merchantService.settle(b.getPeriod());
        return R.ok(n > 0 ? "已生成 " + n + " 张结算单" : "该月没有待结算的已核销订单", null);
    }

    @Override protected void beforeSave(GdSettlement e, boolean isAdd) { throw new BizException("结算单不支持修改"); }
    @Override protected void beforeDelete(List<Long> ids) { throw new BizException("结算单不能删除"); }

    @PutMapping("/pay/{id}")
    @Perm("@:pay")
    @Log(title = "结算单确认打款", type = Log.BizType.UPDATE)
    public R<Void> pay(@PathVariable Long id, @RequestBody PayBody b) {
        merchantService.paySettlement(id, b.getRemark());
        return R.okMsg("已确认打款");
    }
}
