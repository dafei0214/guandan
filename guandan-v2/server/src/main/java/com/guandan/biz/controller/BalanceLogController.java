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

/** 储值余额流水：查询与后台调整 */
@RestController
@RequestMapping("/api/admin/gd/balanceLog")
@RequiredArgsConstructor
public class BalanceLogController extends BaseCrudController<GdBalanceLogService, GdBalanceLog> {
    @Override public String permPrefix() { return "gd:balanceLog"; }
    @Override public String moduleName() { return "余额流水"; }
    private final NameHelper nameHelper;
    private final BalanceService balanceService;

    @Override protected void fill(List<GdBalanceLog> l) { nameHelper.members(l, GdBalanceLog::getMemberId, GdBalanceLog::setMemberName); }

    @Override
    @PostMapping
    @Perm("@:add")
    @Log(title = "调整余额", type = Log.BizType.UPDATE)
    public R<GdBalanceLog> add(@RequestBody GdBalanceLog b) {
        if (b.getMemberId() == null || b.getChangeAmount() == null || b.getChangeAmount().signum() == 0) throw new BizException("请选择会员并填写非零调整金额");
        if (b.getRemark() == null || b.getRemark().isBlank()) throw new BizException("请填写调整原因");
        BigDecimal after = balanceService.change(b.getMemberId(), b.getChangeAmount(), BalanceService.T_ADJUST, null, "后台调整：" + b.getRemark());
        return R.ok("已调整，当前余额 ¥" + BalanceService.money(after), null);
    }

    @Override protected void beforeSave(GdBalanceLog e, boolean isAdd) { throw new BizException("余额流水不支持修改，如需更正请“调整余额”"); }
    @Override protected void beforeDelete(List<Long> ids) { throw new BizException("余额流水不能删除"); }
}
