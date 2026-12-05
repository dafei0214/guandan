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

/** 储值充值订单：查询、退款 */
@RestController
@RequestMapping("/api/admin/gd/rechargeOrder")
@RequiredArgsConstructor
public class RechargeOrderController extends BaseCrudController<GdRechargeOrderService, GdRechargeOrder> {
    @Override public String permPrefix() { return "gd:rechargeOrder"; }
    @Override public String moduleName() { return "充值订单"; }
    private final NameHelper nameHelper;
    private final BalanceService balanceService;

    @Data public static class RefundBody { private String reason; }

    @Override protected void fill(List<GdRechargeOrder> l) { nameHelper.members(l, GdRechargeOrder::getMemberId, GdRechargeOrder::setMemberName); }
    @Override protected void beforeSave(GdRechargeOrder e, boolean isAdd) { throw new BizException("充值订单不支持手工新增或修改"); }
    @Override protected void beforeDelete(List<Long> ids) { throw new BizException("充值订单不能删除"); }

    @PutMapping("/refund/{id}")
    @Perm("@:refund")
    @Log(title = "充值退款", type = Log.BizType.UPDATE)
    public R<Void> refund(@PathVariable Long id, @RequestBody RefundBody b) {
        if (b.getReason() == null || b.getReason().isBlank()) throw new BizException("请填写退款原因");
        balanceService.refundRecharge(id, b.getReason());
        return R.okMsg("已退款");
    }
}
