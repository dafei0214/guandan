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

/** 会员优惠券 */
@RestController
@RequestMapping("/api/admin/gd/memberCoupon")
@RequiredArgsConstructor
public class MemberCouponController extends BaseCrudController<GdMemberCouponService, GdMemberCoupon> {
    @Override public String permPrefix() { return "gd:memberCoupon"; }
    @Override public String moduleName() { return "会员优惠券"; }
    private final NameHelper nameHelper;
    private final CardBizService cardBizService;

    @Override
    protected void fill(List<GdMemberCoupon> list) {
        nameHelper.members(list, GdMemberCoupon::getMemberId, GdMemberCoupon::setMemberName);
        nameHelper.bases(list, GdMemberCoupon::getBaseId, GdMemberCoupon::setBaseName);
    }

    @Override
    protected void beforeSave(GdMemberCoupon c, boolean isAdd) {
        if (isAdd) throw new BizException("优惠券请通过“优惠券模板-发放”生成");
        c.setMemberId(null); c.setCouponCode(null);
    }

    /** 后台核销免费券 */
    @PutMapping("/verify/{id}")
    @Perm("@:verify")
    @Log(title = "后台核销优惠券", type = Log.BizType.UPDATE)
    public R<Void> verify(@PathVariable Long id, @RequestParam(required = false) Long baseId) {
        cardBizService.verifyCoupon(id, baseId, CardBizService.WAY_ADMIN, SecurityUtils.get().getNickname(), "后台核销");
        return R.okMsg("核销成功");
    }
}
