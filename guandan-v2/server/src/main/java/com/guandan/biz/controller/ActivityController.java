package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 营销活动：拼团开卡、限时领券 */
@RestController
@RequestMapping("/api/admin/gd/activity")
@RequiredArgsConstructor
public class ActivityController extends BaseCrudController<GdActivityService, GdActivity> {
    @Override public String permPrefix() { return "gd:activity"; }
    @Override public String moduleName() { return "营销活动"; }
    private final GroupBuyService groupBuyService;
    private final GdCardTypeService cardTypeService;
    private final GdCouponTemplateService templateService;

    @Override
    protected void fill(List<GdActivity> list) { groupBuyService.fill(list, null); }

    @Override
    protected void beforeSave(GdActivity a, boolean isAdd) {
        if (a.getStartTime() == null || a.getEndTime() == null || !a.getEndTime().isAfter(a.getStartTime())) throw new BizException("请设置正确的活动起止时间");
        if (Integer.valueOf(GroupBuyService.T_ACTIVITY_GROUP).equals(a.getActivityType())) {
            GdCardType t = a.getCardTypeId() == null ? null : cardTypeService.getById(a.getCardTypeId());
            if (t == null) throw new BizException("请选择拼团的会员卡类型");
            if (a.getGroupSize() == null || a.getGroupSize() < 2 || a.getGroupSize() > 10) throw new BizException("成团人数需在 2-10 人之间");
            if (a.getGroupPrice() == null || a.getGroupPrice().compareTo(BigDecimal.ZERO) <= 0 || a.getGroupPrice().compareTo(t.getPrice()) >= 0)
                throw new BizException("拼团价需大于 0 且低于原价 ¥" + t.getPrice());
            if (a.getGroupHours() == null) a.setGroupHours(24);
            a.setCouponTemplateId(null);
        } else if (Integer.valueOf(GroupBuyService.T_ACTIVITY_COUPON).equals(a.getActivityType())) {
            if (a.getCouponTemplateId() == null || templateService.getById(a.getCouponTemplateId()) == null) throw new BizException("请选择要发放的优惠券模板");
            if (a.getPerLimit() == null || a.getPerLimit() < 1) a.setPerLimit(1);
            a.setCardTypeId(null); a.setGroupPrice(null); a.setGroupSize(null);
        } else if (Integer.valueOf(GroupBuyService.T_ACTIVITY_LIKE).equals(a.getActivityType())) {
            if (a.getCouponTemplateId() == null || templateService.getById(a.getCouponTemplateId()) == null) throw new BizException("请选择集满后发放的优惠券模板");
            if (a.getLikeTarget() == null || a.getLikeTarget() < 2 || a.getLikeTarget() > 200) throw new BizException("集赞目标需在 2-200 之间");
            if (a.getPerLimit() == null || a.getPerLimit() < 1) a.setPerLimit(1);
            a.setCardTypeId(null); a.setGroupPrice(null); a.setGroupSize(null);
        } else throw new BizException("请选择活动类型");
        if (isAdd) a.setJoinedCount(0); else a.setJoinedCount(null);
    }
}
