package com.guandan.biz.controller;

import com.guandan.biz.entity.GdPromoReward;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 推广掼豆奖励记录（支持单笔立即入账、批量到期入账、手工冲正） */
@RestController
@RequestMapping("/api/admin/gd/promoReward")
@RequiredArgsConstructor
public class PromoRewardController extends BaseCrudController<GdPromoRewardService, GdPromoReward> {
    @Override public String permPrefix() { return "gd:promoReward"; }
    @Override public String moduleName() { return "推广奖励记录"; }
    @Override protected boolean readOnly() { return true; }

    private final NameHelper nameHelper;
    private final PromoBizService promoBizService;

    @Override
    protected void fill(List<GdPromoReward> list) {
        nameHelper.members(list, GdPromoReward::getSourceMemberId, GdPromoReward::setSourceName);
        nameHelper.members(list, GdPromoReward::getBeneficiaryId, GdPromoReward::setBeneficiaryName);
    }

    @PostMapping("/{id}/settle")
    @Perm("gd:promoReward:edit")
    @Log(title = "推广奖励·立即入账", type = Log.BizType.UPDATE)
    public R<Void> settle(@PathVariable Long id) {
        promoBizService.settleSingle(id);
        return R.okMsg("已发放掼豆并标记为已入账");
    }

    @PostMapping("/settle-due")
    @Perm("gd:promoReward:edit")
    @Log(title = "推广奖励·结算到期", type = Log.BizType.UPDATE)
    public R<Integer> settleDue() {
        int n = promoBizService.settleDueRewards();
        return R.ok("本次结算到期奖励 " + n + " 笔", n);
    }

    @PostMapping("/{id}/reverse")
    @Perm("gd:promoReward:edit")
    @Log(title = "推广奖励·手工冲正", type = Log.BizType.UPDATE)
    public R<Void> reverse(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        promoBizService.reverseReward(id, body == null ? null : body.get("reason"));
        return R.okMsg("已冲回（已入账的已从掼豆余额扣回，不足记负数）");
    }
}
