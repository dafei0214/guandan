package com.guandan.biz.controller;

import com.guandan.biz.entity.GdInvoiceApply;
import com.guandan.biz.service.GdInvoiceApplyService;
import com.guandan.biz.service.NameHelper;
import com.guandan.biz.service.VipAndStoreService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** PC 后台：电子发票申请与开票台账 */
@RestController
@RequestMapping("/api/admin/gd/invoiceApply")
@RequiredArgsConstructor
public class InvoiceApplyController extends BaseCrudController<GdInvoiceApplyService, GdInvoiceApply> {
    private final VipAndStoreService vipStore;
    private final NameHelper nameHelper;

    @Override public String permPrefix() { return "gd:invoiceApply"; }
    @Override public String moduleName() { return "电子发票台账"; }
    @Override protected boolean readOnly() { return true; }

    @Data public static class AuditBody { private boolean approve; private String invoiceNo; private String invoiceUrl; private String remark; }

    @Override
    protected void fill(List<GdInvoiceApply> list) {
        if (list == null || list.isEmpty()) return;
        nameHelper.members(list, GdInvoiceApply::getMemberId, GdInvoiceApply::setMemberName);
    }

    @PostMapping("/{id}/audit")
    @Perm("@:audit")
    @Log(title = "审核电子发票申请", type = Log.BizType.UPDATE)
    public R<GdInvoiceApply> audit(@PathVariable Long id, @RequestBody AuditBody b) {
        return R.ok(b.isApprove() ? "已开具发票" : "已驳回",
                vipStore.auditInvoice(id, b.isApprove(), b.getInvoiceNo(), b.getInvoiceUrl(), b.getRemark(), SecurityUtils.username()));
    }
}
