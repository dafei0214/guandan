package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 钱包：储值充值、余额流水、余额支付开卡 */
@RestController
@RequestMapping("/api/app/wallet")
@RequiredArgsConstructor
public class AppWalletController {
    private final BalanceService balanceService;
    private final GdBalanceLogService logService;
    private final GdRechargeOrderService rechargeService;
    private final PaymentGuard paymentGuard;

    @Data public static class RechargeBody { private Long planId; private BigDecimal amount; }

    @GetMapping
    public R<Map<String, Object>> wallet() { return R.ok(balanceService.wallet(SecurityUtils.userId())); }

    @GetMapping("/logs")
    public R<PageResult<GdBalanceLog>> logs(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "15") long pageSize) {
        return R.ok(PageResult.of(logService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdBalanceLog>().eq(GdBalanceLog::getMemberId, SecurityUtils.userId()).orderByDesc(GdBalanceLog::getId))));
    }

    @GetMapping("/recharges")
    public R<List<GdRechargeOrder>> recharges() {
        return R.ok(rechargeService.list(new LambdaQueryWrapper<GdRechargeOrder>().eq(GdRechargeOrder::getMemberId, SecurityUtils.userId()).in(GdRechargeOrder::getPayStatus, 1, 3).orderByDesc(GdRechargeOrder::getId).last("limit 30")));
    }

    @PostMapping("/recharge")
    public R<GdRechargeOrder> recharge(@RequestBody RechargeBody b) { return R.ok(balanceService.createRecharge(SecurityUtils.userId(), b.getPlanId(), b.getAmount())); }

    /** 模拟支付充值订单 */
    @PostMapping("/recharge/{orderNo}/pay")
    public R<Map<String, Object>> pay(@PathVariable String orderNo) {
        paymentGuard.assertMockEnabled();
        BigDecimal after = balanceService.rechargePaid(orderNo, SecurityUtils.userId(), BalanceService.CH_MOCK, "MOCK" + System.currentTimeMillis());
        return R.ok("充值成功，当前余额 ¥" + BalanceService.money(after), Map.of("balance", after));
    }

    /** 余额支付开卡订单（含拼团） */
    @PostMapping("/payCard/{orderNo}")
    public R<GdMemberCard> payCard(@PathVariable String orderNo) { return R.ok(balanceService.payCardOrder(SecurityUtils.userId(), orderNo)); }
}
