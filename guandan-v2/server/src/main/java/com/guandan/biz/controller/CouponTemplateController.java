package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 优惠券模板 */
@RestController
@RequestMapping("/api/admin/gd/couponTemplate")
@RequiredArgsConstructor
public class CouponTemplateController extends BaseCrudController<GdCouponTemplateService, GdCouponTemplate> {
    @Override public String permPrefix() { return "gd:couponTemplate"; }
    @Override public String moduleName() { return "优惠券模板"; }
    private final NameHelper nameHelper;
    private final CouponBizService couponBizService;

    @Data
    public static class IssueBody { private Long templateId; private List<Long> memberIds; }

    @Override
    protected void fill(List<GdCouponTemplate> list) { nameHelper.bases(list, GdCouponTemplate::getBaseId, GdCouponTemplate::setBaseName); }

    @Override
    protected void beforeSave(GdCouponTemplate t, boolean isAdd) {
        if (isAdd) {
            if (t.getStatus() == null) t.setStatus(0);
            if (t.getIssuedCount() == null) t.setIssuedCount(0);
            if (t.getTotalCount() == null) t.setTotalCount(-1);
            if (t.getFreeTimes() == null) t.setFreeTimes(1);
            if (t.getCouponType() == null) t.setCouponType(1);
            if (t.getValidDays() == null) t.setValidDays(30);
        } else t.setIssuedCount(null);
    }

    /** 手动发放 */
    @PostMapping("/issue")
    @Perm("@:issue")
    @Log(title = "优惠券发放", type = Log.BizType.INSERT)
    public R<Void> issue(@RequestBody IssueBody b) {
        if (b.getMemberIds() == null || b.getMemberIds().isEmpty()) throw new BizException("请选择会员");
        return R.okMsg("成功发放 " + couponBizService.manualIssue(b.getTemplateId(), b.getMemberIds()) + " 张");
    }
}
