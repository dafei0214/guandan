package com.guandan.biz.controller;

import com.guandan.biz.entity.GdPromoRule;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/** 推广奖励规则版本管理 */
@RestController
@RequestMapping("/api/admin/gd/promoRule")
@RequiredArgsConstructor
public class PromoRuleController extends BaseCrudController<GdPromoRuleService, GdPromoRule> {
    @Override public String permPrefix() { return "gd:promoRule"; }
    @Override public String moduleName() { return "推广奖励规则"; }

    private final PromoBizService promoBizService;

    @Override
    protected void beforeSave(GdPromoRule r, boolean isAdd) {
        if (r.getVersion() == null || r.getVersion().isBlank()) throw new BizException("请填写规则版本号");
        if (r.getName() == null || r.getName().isBlank()) throw new BizException("请填写规则名称");
        if (r.getStatus() == null) r.setStatus(1);
        if (r.getStatus() == 0 && r.getPublishTime() == null) r.setPublishTime(LocalDateTime.now());
    }

    @PostMapping("/{id}/publish")
    @Perm("gd:promoRule:edit")
    @Log(title = "发布推广奖励规则", type = Log.BizType.UPDATE)
    public R<Void> publish(@PathVariable Long id) {
        promoBizService.publishRule(id);
        return R.okMsg("规则已发布生效，历史生效版本已归档");
    }
}
