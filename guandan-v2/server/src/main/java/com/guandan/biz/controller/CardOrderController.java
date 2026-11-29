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

/** 开卡订单 */
@RestController
@RequestMapping("/api/admin/gd/cardOrder")
@RequiredArgsConstructor
public class CardOrderController extends BaseCrudController<GdCardOrderService, GdCardOrder> {
    @Override public String permPrefix() { return "gd:cardOrder"; }
    @Override public String moduleName() { return "开卡订单"; }
    private final NameHelper nameHelper;
    private final CardBizService cardBizService;

    @Override
    protected void fill(List<GdCardOrder> list) {
        nameHelper.members(list, GdCardOrder::getMemberId, GdCardOrder::setMemberName);
        nameHelper.bases(list, GdCardOrder::getBaseId, GdCardOrder::setBaseName);
    }

    @Override
    @PostMapping
    @Perm("@:add")
    @Log(title = "开卡订单", type = Log.BizType.INSERT)
    public R<GdCardOrder> add(@RequestBody GdCardOrder o) {
        return R.ok(cardBizService.createOrder(o.getMemberId(), o.getCardTypeId(), o.getBaseId()));
    }

    /** 线下收款确认（后台代开卡） */
    @PutMapping("/confirm/{orderNo}")
    @Perm("@:confirm")
    @Log(title = "开卡订单", type = Log.BizType.UPDATE)
    public R<Void> confirm(@PathVariable String orderNo) {
        cardBizService.paySuccess(orderNo, 3, "OFFLINE-" + System.currentTimeMillis());
        return R.okMsg("已确认收款，会员卡已发放");
    }

    @PutMapping("/cancel/{id}")
    @Perm("@:edit")
    @Log(title = "开卡订单", type = Log.BizType.UPDATE)
    public R<Void> cancel(@PathVariable Long id) {
        boolean ok = service.update(new LambdaUpdateWrapper<GdCardOrder>().eq(GdCardOrder::getId, id).eq(GdCardOrder::getPayStatus, 0).set(GdCardOrder::getPayStatus, 2));
        if (!ok) throw new BizException("仅待支付订单可取消");
        return R.ok();
    }
}
