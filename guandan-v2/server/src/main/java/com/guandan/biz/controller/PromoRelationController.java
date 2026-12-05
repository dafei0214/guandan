package com.guandan.biz.controller;

import com.guandan.biz.entity.GdPromoRelation;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 会员推广归属关系（含运营人工改绑，防自邀/防成环） */
@RestController
@RequestMapping("/api/admin/gd/promoRelation")
@RequiredArgsConstructor
public class PromoRelationController extends BaseCrudController<GdPromoRelationService, GdPromoRelation> {
    @Override public String permPrefix() { return "gd:promoRelation"; }
    @Override public String moduleName() { return "推广关系"; }
    @Override protected boolean readOnly() { return true; }

    private final NameHelper nameHelper;
    private final PromoBizService promoBizService;

    @Data
    public static class RebindBody { private Long memberId; private Long newPromoterId; private String reason; }

    @Override
    protected void fill(List<GdPromoRelation> list) {
        nameHelper.members(list, GdPromoRelation::getMemberId, GdPromoRelation::setMemberName);
        nameHelper.members(list, GdPromoRelation::getPromoterId, GdPromoRelation::setPromoterName);
        nameHelper.members(list, GdPromoRelation::getAgentL2Id, GdPromoRelation::setAgentL2Name);
        nameHelper.members(list, GdPromoRelation::getAgentL1Id, GdPromoRelation::setAgentL1Name);
    }

    @PostMapping("/rebind")
    @Perm("gd:promoRelation:edit")
    @Log(title = "推广关系·人工改绑", type = Log.BizType.UPDATE)
    public R<GdPromoRelation> rebind(@RequestBody RebindBody b) {
        if (b.getMemberId() == null || b.getNewPromoterId() == null) throw new BizException("请选择会员与新推广人");
        return R.ok("改绑成功", promoBizService.rebindRelation(b.getMemberId(), b.getNewPromoterId(), b.getReason(), SecurityUtils.username()));
    }
}
