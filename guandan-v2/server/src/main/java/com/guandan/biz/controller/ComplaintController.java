package com.guandan.biz.controller;

import com.guandan.biz.entity.GdComplaint;
import com.guandan.biz.service.GdComplaintService;
import com.guandan.biz.service.NameHelper;
import com.guandan.biz.service.ThreeLedgerOpsService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/** PC 后台：投诉 24h SLA 与封号 7 日申诉裁定台 */
@RestController
@RequestMapping("/api/admin/gd/complaint")
@RequiredArgsConstructor
public class ComplaintController extends BaseCrudController<GdComplaintService, GdComplaint> {
    private final ThreeLedgerOpsService ops;
    private final NameHelper nameHelper;

    @Override public String permPrefix() { return "gd:complaint"; }
    @Override public String moduleName() { return "投诉与申诉工单"; }
    @Override protected boolean readOnly() { return true; }

    @Data public static class ReplyBody { private String note; }
    @Data public static class RuleBody { private String action; private String note; }

    @Override
    protected void fill(List<GdComplaint> list) {
        if (list == null || list.isEmpty()) return;
        nameHelper.members(list, GdComplaint::getMemberId, GdComplaint::setMemberName);
        LocalDateTime now = LocalDateTime.now();
        for (GdComplaint c : list) {
            c.setSlaOverdue(c.getFirstReplyTime() == null && c.getSlaDeadline() != null && c.getSlaDeadline().isBefore(now));
        }
    }

    @PostMapping("/{id}/reply")
    @Perm("@:reply")
    @Log(title = "投诉24h首次响应", type = Log.BizType.UPDATE)
    public R<GdComplaint> reply(@PathVariable Long id, @RequestBody ReplyBody b) {
        return R.ok("已记录首次响应", ops.replyComplaint(id, b.getNote(), SecurityUtils.username()));
    }

    @PostMapping("/{id}/rule")
    @Perm("@:rule")
    @Log(title = "投诉与申诉最终裁定", type = Log.BizType.UPDATE)
    public R<GdComplaint> rule(@PathVariable Long id, @RequestBody RuleBody b) {
        return R.ok("裁定已完成", ops.ruleComplaint(id, b.getAction(), b.getNote(), SecurityUtils.username()));
    }
}
