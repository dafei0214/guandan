package com.guandan.biz.controller;

import com.guandan.biz.entity.GdEventSplitLedger;
import com.guandan.biz.service.GdEventSplitLedgerService;
import com.guandan.biz.service.NameHelper;
import com.guandan.biz.service.ThreeLedgerOpsService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** PC 后台：赛事报名费 25%×4 四向自动分账只读台账（防篡改） */
@RestController
@RequestMapping("/api/admin/gd/eventSplit")
@RequiredArgsConstructor
public class EventSplitController extends BaseCrudController<GdEventSplitLedgerService, GdEventSplitLedger> {
    private final ThreeLedgerOpsService ops;
    private final NameHelper nameHelper;

    @Override public String permPrefix() { return "gd:eventSplit"; }
    @Override public String moduleName() { return "四向分账台账"; }
    @Override protected boolean readOnly() { return true; }

    @Override
    protected void fill(List<GdEventSplitLedger> list) {
        if (list == null || list.isEmpty()) return;
        nameHelper.members(list, GdEventSplitLedger::getMemberId, GdEventSplitLedger::setMemberName);
    }

    @GetMapping("/preview-pool")
    @Perm("@:list")
    public R<Map<String, Object>> previewPool(@RequestParam(required = false) Long eventId,
                                              @RequestParam(required = false) Integer players) {
        return R.ok(ops.previewPrizePool(eventId, players));
    }

    @PostMapping("/settle-pool/{eventId}")
    @Perm("@:settle")
    @Log(title = "核发赛事名次奖池", type = Log.BizType.UPDATE)
    public R<Integer> settlePool(@PathVariable Long eventId) {
        int n = ops.settleEventPool(eventId, SecurityUtils.username());
        return R.ok("已核发 " + n + " 笔奖池记录", n);
    }
}
