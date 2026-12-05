package com.guandan.biz.app;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** H5 / 小程序端 v3.2：五档平台会员、最优折试算、银票、门店开台点茶收银、电子发票、投诉与申诉 */
@RestController
@RequestMapping("/api/app/ops")
@RequiredArgsConstructor
public class AppOpsController {
    private final VipAndStoreService vipStore;
    private final ThreeLedgerOpsService ops;

    @Data public static class BuyVipBody { private String planCode; private Integer payChannel; private Integer months; }
    @Data public static class SilverBody { private BigDecimal amount; private Integer payChannel; }
    @Data public static class OpenSessBody { private Long baseId; private Long tableId; private Integer minutes; private Integer players; private String lockerNote; }
    @Data public static class ExtendBody { private Integer addMinutes; }
    @Data public static class TeaBody { private List<Map<String, Object>> items; }
    @Data public static class SettleBody { private String payMethod; }

    /* ---------- 五档平台会员 & 最优折 & 掼豆补差 ---------- */
    @Anonymous @GetMapping("/vip/plans")
    public R<List<GdVipPlan>> vipPlans() { return R.ok(vipStore.listActivePlans()); }

    @GetMapping("/vip/my")
    public R<Map<String, Object>> myVip() { return R.ok(vipStore.myVipStatus(SecurityUtils.userId())); }

    @PostMapping("/vip/buy")
    public R<GdMemberVip> buyVip(@RequestBody BuyVipBody b) {
        int ch = b.getPayChannel() == null ? BalanceService.CH_BALANCE : b.getPayChannel();
        return R.ok("开通成功", vipStore.buyVip(SecurityUtils.userId(), b.getPlanCode(), ch));
    }

    @PostMapping("/vip/renew-beans")
    public R<GdMemberVip> renewByBeans(@RequestBody BuyVipBody b) {
        int m = b.getMonths() == null ? 1 : b.getMonths();
        return R.ok("兑换成功", vipStore.renewByBeans(SecurityUtils.userId(), b.getPlanCode(), m));
    }

    @Anonymous @GetMapping("/pricing/best")
    public R<Map<String, Object>> bestPrice(@RequestParam(defaultValue = "EVENT") String scene,
                                            @RequestParam(required = false) Long baseId,
                                            @RequestParam BigDecimal amount,
                                            @RequestParam(required = false) Integer promoPct) {
        Long uid = SecurityUtils.get() == null ? null : SecurityUtils.get().getUserId();
        return R.ok(vipStore.calcBestPrice(uid, scene, baseId, amount, promoPct));
    }

    @Anonymous @GetMapping("/pricing/bean-mix")
    public R<Map<String, Object>> beanMix(@RequestParam(defaultValue = "20") BigDecimal feeAmount,
                                          @RequestParam(defaultValue = "0") int beans) {
        return R.ok(ops.beanMixCalc(feeAmount, beans));
    }

    /* ---------- 银票预付 ---------- */
    @GetMapping("/silver/logs")
    public R<List<GdSilverTicketLog>> silverLogs() { return R.ok(vipStore.silverLogs(SecurityUtils.userId())); }

    @PostMapping("/silver/recharge")
    public R<Map<String, Object>> rechargeSilver(@RequestBody SilverBody b) {
        int ch = b.getPayChannel() == null ? BalanceService.CH_MOCK : b.getPayChannel();
        BigDecimal after = vipStore.rechargeSilver(SecurityUtils.userId(), b.getAmount(), ch);
        return R.ok("银票充值成功", Map.of("silverBalance", after));
    }

    /* ---------- 门店实时开台收银 ---------- */
    @Anonymous @GetMapping("/base/{baseId}/tables")
    public R<List<Map<String, Object>>> tableBoard(@PathVariable Long baseId) { return R.ok(vipStore.baseTableBoard(baseId)); }

    @GetMapping("/sessions/my")
    public R<List<GdTableSession>> mySessions() { return R.ok(vipStore.mySessions(SecurityUtils.userId())); }

    @PostMapping("/sessions/open")
    public R<GdTableSession> openSession(@RequestBody OpenSessBody b) {
        return R.ok("开台成功", vipStore.openSession(SecurityUtils.userId(), b.getBaseId(), b.getTableId(),
                b.getMinutes() == null ? 180 : b.getMinutes(), b.getPlayers() == null ? 4 : b.getPlayers(), b.getLockerNote()));
    }

    @PostMapping("/sessions/{id}/extend")
    public R<GdTableSession> extend(@PathVariable Long id, @RequestBody ExtendBody b) {
        return R.ok("续时成功", vipStore.extendSession(id, b.getAddMinutes() == null ? 60 : b.getAddMinutes(), SecurityUtils.userId(), false));
    }

    @PostMapping("/sessions/{id}/tea")
    public R<GdTableSession> addTea(@PathVariable Long id, @RequestBody TeaBody b) {
        return R.ok("加单成功", vipStore.addTeaItems(id, b.getItems(), SecurityUtils.userId(), false));
    }

    @PostMapping("/sessions/{id}/settle")
    public R<GdTableSession> settle(@PathVariable Long id, @RequestBody SettleBody b) {
        return R.ok("结账成功", vipStore.settleSession(id, b.getPayMethod(), SecurityUtils.userId(), false));
    }

    @PostMapping("/sessions/{id}/cancel")
    public R<GdTableSession> cancelSession(@PathVariable Long id) {
        return R.ok("已取消开台", vipStore.cancelSession(id, SecurityUtils.userId(), false));
    }

    /* ---------- 电子发票 ---------- */
    @GetMapping("/invoices/my")
    public R<List<GdInvoiceApply>> myInvoices() { return R.ok(vipStore.myInvoices(SecurityUtils.userId())); }

    @PostMapping("/invoices")
    public R<GdInvoiceApply> applyInvoice(@RequestBody GdInvoiceApply body) {
        return R.ok("开票申请已提交", vipStore.applyInvoice(SecurityUtils.userId(), body));
    }

    /* ---------- 投诉 24h / 封号 7 日申诉 ---------- */
    @GetMapping("/complaints/my")
    public R<List<GdComplaint>> myComplaints() { return R.ok(ops.myComplaints(SecurityUtils.userId())); }

    @PostMapping("/complaints")
    public R<GdComplaint> submitComplaint(@RequestBody GdComplaint body) {
        return R.ok("已受理，承诺 24 小时内首次响应", ops.submitComplaint(SecurityUtils.userId(), body));
    }

    @PostMapping("/complaints/{id}/confirm")
    public R<GdComplaint> confirmComplaint(@PathVariable Long id) {
        return R.ok("已确认归档", ops.confirmComplaint(id, SecurityUtils.userId()));
    }
}
