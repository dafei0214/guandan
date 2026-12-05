package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.GdDailyReconcile;
import com.guandan.biz.entity.GdStoreAssessment;
import com.guandan.biz.service.GdDailyReconcileService;
import com.guandan.biz.service.ThreeLedgerOpsService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/** PC 后台：首屏 8 数 KPI + 三套账日结对账 + 月结三表 + 门店 4 项考核（只读防篡改） */
@RestController
@RequestMapping("/api/admin/gd/reconcile")
@RequiredArgsConstructor
public class ReconcileController extends BaseCrudController<GdDailyReconcileService, GdDailyReconcile> {
    private final ThreeLedgerOpsService ops;

    @Override public String permPrefix() { return "gd:reconcile"; }
    @Override public String moduleName() { return "三套账日结台账"; }
    @Override protected boolean readOnly() { return true; }

    @GetMapping("/kpi8")
    @Perm("@:list")
    public R<Map<String, Object>> kpi8() { return R.ok(ops.kpi8()); }

    @PostMapping("/run")
    @Perm("@:run")
    @Log(title = "执行三套账日结对账", type = Log.BizType.OTHER)
    public R<GdDailyReconcile> run(@RequestParam(required = false) String bizDate) {
        return R.ok("对账完成", ops.runDailyReconcile(bizDate, SecurityUtils.username()));
    }

    @PostMapping("/{id}/check")
    @Perm("@:edit")
    @Log(title = "人工核销对账差异", type = Log.BizType.UPDATE)
    public R<Void> check(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String note = body == null ? "人工复核一致" : body.getOrDefault("note", "人工复核一致");
        service.update(null, new LambdaUpdateWrapper<GdDailyReconcile>()
                .eq(GdDailyReconcile::getId, id)
                .set(GdDailyReconcile::getStatus, 2)
                .set(GdDailyReconcile::getAlertMsg, note)
                .set(GdDailyReconcile::getCheckedBy, SecurityUtils.username())
                .set(GdDailyReconcile::getCheckedTime, LocalDateTime.now()));
        return R.okMsg("已人工核销");
    }

    @GetMapping("/monthly")
    @Perm("@:list")
    public R<Map<String, Object>> monthly(@RequestParam(required = false) String period) {
        return R.ok(ops.monthlyThreeReports(period));
    }

    @GetMapping("/assessments")
    @Perm("@:list")
    public R<List<GdStoreAssessment>> assessments(@RequestParam(required = false) String period) {
        return R.ok(ops.listAssessments(period));
    }

    @PostMapping("/assessments/run")
    @Perm("@:assess")
    @Log(title = "生成门店四项月度考核", type = Log.BizType.OTHER)
    public R<List<GdStoreAssessment>> runAssessments(@RequestParam(required = false) String period) {
        return R.ok("门店考核已更新", ops.runStoreAssessment(period));
    }

    @PostMapping("/match-lifecycle/run")
    @Perm("@:run")
    @Log(title = "执行约局自动取消与24h复盘推送", type = Log.BizType.OTHER)
    public R<Map<String, Integer>> runMatchLifecycle() {
        return R.ok("执行完成", ops.processMatchAutoCancelAndRecap());
    }
}
