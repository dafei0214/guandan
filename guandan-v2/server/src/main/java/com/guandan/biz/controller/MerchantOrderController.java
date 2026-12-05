package com.guandan.biz.controller;

import com.guandan.biz.entity.GdMerchantOrder;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 商家引流核销订单（支持基地馆长数据范围隔离 + 扫码核销） */
@RestController
@RequestMapping("/api/admin/gd/merchantOrder")
@RequiredArgsConstructor
public class MerchantOrderController extends BaseCrudController<GdMerchantOrderService, GdMerchantOrder> {
    @Override public String permPrefix() { return "gd:merchantOrder"; }
    @Override public String moduleName() { return "引流核销订单"; }
    @Override protected String scopeColumn() { return "base_id"; }
    private final NameHelper nameHelper;
    private final V25BizService v25;

    @Override
    protected void fill(List<GdMerchantOrder> list) {
        nameHelper.bases(list, GdMerchantOrder::getBaseId, GdMerchantOrder::setBaseName);
        nameHelper.members(list, GdMerchantOrder::getMemberId, GdMerchantOrder::setMemberName);
    }

    @PostMapping("/verify")
    @Perm("gd:merchantOrder:verify")
    @Log(title = "商家订单核销", type = Log.BizType.UPDATE)
    public R<GdMerchantOrder> verify(@RequestBody Map<String, Object> body) {
        Long id = body.get("id") == null ? null : Long.valueOf(String.valueOf(body.get("id")));
        String code = body.get("verifyCode") == null ? null : String.valueOf(body.get("verifyCode"));
        return R.ok("核销成功", v25.verifyMerchantOrder(code, id, SecurityUtils.scopeBaseId(), SecurityUtils.get().getNickname()));
    }

    @PostMapping("/{id}/refund")
    @Perm("gd:merchantOrder:refund")
    @Log(title = "商家订单退款", type = Log.BizType.UPDATE)
    public R<Void> refund(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        String reason = body != null && body.get("reason") != null ? String.valueOf(body.get("reason")) : "管理员操作退款";
        v25.refundMerchantOrder(id, null, reason);
        return R.okMsg("已模拟原路退款并回退库存");
    }
}
