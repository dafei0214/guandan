package com.guandan.biz.controller;

import com.guandan.biz.entity.GdPaymentOrder;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** 统一支付与退款流水（7 类业务统一事件中心 + 对账汇总，已预留微信支付 V3 网关通道） */
@RestController
@RequestMapping("/api/admin/gd/paymentOrder")
@RequiredArgsConstructor
public class PaymentOrderController extends BaseCrudController<GdPaymentOrderService, GdPaymentOrder> {
    @Override public String permPrefix() { return "gd:paymentOrder"; }
    @Override public String moduleName() { return "支付与退款流水"; }
    @Override protected boolean readOnly() { return true; }
    private final NameHelper nameHelper;
    private final V25BizService v25;
    private final PaymentCenterService paymentCenter;

    @Override
    protected void fill(List<GdPaymentOrder> list) {
        nameHelper.members(list, GdPaymentOrder::getMemberId, GdPaymentOrder::setMemberName);
    }

    @GetMapping("/reconcile")
    @Perm("gd:paymentOrder:list")
    public R<Map<String, Object>> reconcile(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return R.ok(paymentCenter.reconcile(startDate, endDate));
    }

    @PostMapping("/{orderNo}/confirm")
    @Perm("gd:paymentOrder:edit")
    @Log(title = "支付流水·后台确认收款", type = Log.BizType.UPDATE)
    public R<GdPaymentOrder> confirmPay(@PathVariable String orderNo) {
        return R.ok("已确认收款并生效", v25.mockPayOrder(orderNo, null, true));
    }

    @PostMapping("/{id}/refund")
    @Perm("gd:paymentOrder:refund")
    @Log(title = "支付流水·退款审核", type = Log.BizType.UPDATE)
    public R<Void> refund(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean approve = !Boolean.FALSE.equals(body.get("approve"));
        String remark = body.get("remark") == null ? "" : String.valueOf(body.get("remark"));
        v25.auditRefund(id, approve, remark);
        return R.okMsg(approve ? "已审核通过并原路模拟退款（关联推广掼豆已自动冲回）" : "已驳回退款申请");
    }
}
