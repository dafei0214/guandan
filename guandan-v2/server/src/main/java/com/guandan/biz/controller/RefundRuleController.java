package com.guandan.biz.controller;

import com.guandan.biz.entity.GdRefundRule;
import com.guandan.biz.service.GdRefundRuleService;
import com.guandan.biz.service.RealAuthComplianceService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

/** PC 后台：可配置预收款退款规则 + 小程序首审灰度功能开关 */
@RestController
@RequestMapping("/api/admin/gd/refundRule")
@RequiredArgsConstructor
public class RefundRuleController extends BaseCrudController<GdRefundRuleService, GdRefundRule> {
    private final RealAuthComplianceService complianceService;

    @Override public String permPrefix() { return "gd:refundRule"; }
    @Override public String moduleName() { return "退款规则模板"; }

    @Override
    protected void beforeSave(GdRefundRule e, boolean isAdd) {
        if (e.getBizType() == null || e.getBizType().isBlank()) throw new BizException("请填写业务编码");
        e.setBizType(e.getBizType().trim().toUpperCase(Locale.ROOT));
        if (e.getBizName() == null || e.getBizName().isBlank()) throw new BizException("请填写业务名称");
        if (e.getPartialRate() != null && (e.getPartialRate() < 0 || e.getPartialRate() > 100)) {
            throw new BizException("部分退款比例须在 0~100 之间");
        }
        if (e.getStatus() == null) e.setStatus(0);
    }

    @GetMapping("/switches")
    @Perm("@:list")
    public R<Map<String, Object>> switches() {
        return R.ok(complianceService.adminSwitches());
    }

    @PostMapping("/switches")
    @Perm("@:config")
    @Log(title = "保存小程序首审与合规开关", type = Log.BizType.UPDATE)
    public R<Map<String, Object>> saveSwitches(@RequestBody Map<String, Object> body) {
        return R.ok("配置已生效", complianceService.saveAdminSwitches(body, SecurityUtils.username()));
    }
}
