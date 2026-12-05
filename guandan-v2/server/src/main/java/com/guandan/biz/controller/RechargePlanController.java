package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 储值充值套餐 */
@RestController
@RequestMapping("/api/admin/gd/rechargePlan")
@RequiredArgsConstructor
public class RechargePlanController extends BaseCrudController<GdRechargePlanService, GdRechargePlan> {
    @Override public String permPrefix() { return "gd:rechargePlan"; }
    @Override public String moduleName() { return "充值套餐"; }

    @Override
    protected void beforeSave(GdRechargePlan p, boolean isAdd) {
        if (p.getPayAmount() == null || p.getPayAmount().signum() <= 0) throw new BizException("充值金额需大于 0");
        if (p.getGiftAmount() == null) p.setGiftAmount(BigDecimal.ZERO);
        if (p.getGiftAmount().signum() < 0) throw new BizException("赠送金额不能为负");
    }
}
