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
        r.setNewUserBeans(checkBeans(r.getNewUserBeans(), "新人注册豆"));
        r.setMemberRegBeans(checkBeans(r.getMemberRegBeans(), "会员直推注册豆"));
        r.setMemberFirstBeans(checkBeans(r.getMemberFirstBeans(), "会员直推首单豆"));
        r.setAgentRegBeans(checkBeans(r.getAgentRegBeans(), "代理直推注册豆"));
        r.setAgentFirstBeans(checkBeans(r.getAgentFirstBeans(), "代理直推首单豆"));
        r.setRegionRegBeans(checkBeans(r.getRegionRegBeans(), "区域注册奖励豆"));
        r.setRegionFirstBeans(checkBeans(r.getRegionFirstBeans(), "区域首单奖励豆"));
        r.setMemberOrderRate(checkRate(r.getMemberOrderRate(), "会员消费比例"));
        r.setAgentOrderRate(checkRate(r.getAgentOrderRate(), "代理消费比例"));
        r.setRegionOrderRate(checkRate(r.getRegionOrderRate(), "区域消费比例"));
        int days = r.getSettleDays() == null ? 7 : r.getSettleDays();
        if (days < 0 || days > 90) throw new BizException("入账等待天数须在 0 ~ 90 天之间");
        r.setSettleDays(days);
        if (r.getStatus() == null) r.setStatus(1);
        if (r.getStatus() == 0 && r.getPublishTime() == null) r.setPublishTime(LocalDateTime.now());
    }

    private static int checkBeans(Integer v, String label) {
        int n = v == null ? 0 : v;
        if (n < 0 || n > 100000) throw new BizException(label + "须在 0 ~ 100,000 之间");
        return n;
    }

    private static java.math.BigDecimal checkRate(java.math.BigDecimal v, String label) {
        java.math.BigDecimal d = v == null ? java.math.BigDecimal.ZERO : v;
        if (d.signum() < 0 || d.compareTo(new java.math.BigDecimal("100")) > 0) {
            throw new BizException(label + "须在 0% ~ 100% 之间");
        }
        return d.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @PostMapping("/{id}/publish")
    @Perm("gd:promoRule:edit")
    @Log(title = "发布推广奖励规则", type = Log.BizType.UPDATE)
    public R<Void> publish(@PathVariable Long id) {
        promoBizService.publishRule(id);
        return R.okMsg("规则已发布生效，历史生效版本已归档");
    }
}
