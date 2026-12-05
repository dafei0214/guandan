package com.guandan.biz;

import com.guandan.biz.app.AppOpsController;
import com.guandan.biz.controller.*;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * v3.2 五档会员/最优折不叠加 + 门店开台点茶/银票/发票 + 四向分账/三套账日结/门店考核 + 投诉24h/约局等级区间集成测试。
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "guandan.storage.type=local",
        "guandan.db.auto-init=false",
        "guandan.ai.online-enabled=false"
})
class V32IntegrationTest {

    @Autowired private AppOpsController appOps;
    @Autowired private EventSplitController adminSplit;
    @Autowired private ReconcileController adminRec;
    @Autowired private InvoiceApplyController adminInv;
    @Autowired private ComplaintController adminCmp;
    @Autowired private BeanService beanService;
    @Autowired private PaymentCenterService paymentCenter;
    @Autowired private MatchBizService matchBiz;
    @Autowired private ThreeLedgerOpsService opsService;
    @Autowired private GdBaseTableService tableService;
    @Autowired private GdMemberService memberService;

    @AfterEach
    void clear() { SecurityUtils.clear(); }

    private void loginApp(long uid) {
        LoginUser u = new LoginUser();
        u.setUserId(uid); u.setUserType(LoginUser.TYPE_APP); u.setUsername("m" + uid); u.setNickname("牌友" + uid);
        SecurityUtils.set(u);
    }

    private void loginAdmin(String username) {
        LoginUser u = new LoginUser();
        u.setUserId("admin".equals(username) ? 1L : 2L);
        u.setUserType(LoginUser.TYPE_ADMIN); u.setUsername(username); u.setNickname(username);
        SecurityUtils.set(u);
    }

    @Test
    void vipFiveTiersBeanRenewAndBestDiscountNoStacking() {
        assertEquals(5, appOps.vipPlans().getData().size());

        // 1. 发放 2500 掼豆 -> 2000 豆兑换 1 个月掼友卡（8折赛事）
        loginApp(20L);
        beanService.change(20L, 2500, BeanService.S_ADJUST, "TEST", 0L, "测试充值豆");
        AppOpsController.BuyVipBody rb = new AppOpsController.BuyVipBody();
        rb.setPlanCode("FRIEND"); rb.setMonths(1);
        GdMemberVip mv = appOps.renewByBeans(rb).getData();
        assertEquals("FRIEND", mv.getPlanCode());
        assertEquals(2000, mv.getBeansUsed());

        // 2. 最优折不叠加：掼友卡 8 折 vs 活动 7 折 -> 必须取 7 折（70.00），不可叠加为 56.00！
        Map<String, Object> best = appOps.bestPrice("EVENT", 7L, new BigDecimal("100.00"), 70).getData();
        assertEquals(0, new BigDecimal("70.00").compareTo((BigDecimal) best.get("finalAmount")));

        // 3. 付费开通黑金卡(模拟支付) -> 常规赛免报名费(0.00) & 包间 6 折(60.00)
        AppOpsController.BuyVipBody bb = new AppOpsController.BuyVipBody();
        bb.setPlanCode("BLACK"); bb.setPayChannel(BalanceService.CH_MOCK);
        appOps.buyVip(bb);
        Map<String, Object> evPrice = appOps.bestPrice("EVENT", 7L, new BigDecimal("100.00"), 70).getData();
        assertEquals(0, BigDecimal.ZERO.compareTo((BigDecimal) evPrice.get("finalAmount")));
        Map<String, Object> rmPrice = appOps.bestPrice("ROOM", 7L, new BigDecimal("100.00"), 75).getData();
        assertEquals(0, new BigDecimal("60.00").compareTo((BigDecimal) rmPrice.get("finalAmount")));
    }

    @Test
    void storeSessionSilverTicketAndInvoiceLifecycle() {
        loginApp(21L);
        // 1. 充入银票 ¥500
        AppOpsController.SilverBody sb = new AppOpsController.SilverBody();
        sb.setAmount(new BigDecimal("500.00")); sb.setPayChannel(BalanceService.CH_MOCK);
        appOps.rechargeSilver(sb);

        // 2. 选择两江旗舰店(#7)一张空闲赛台开台 -> 续时 60 分钟 -> 加单功夫茶 -> 银票结账
        GdBaseTable free = tableService.lambdaQuery().eq(GdBaseTable::getBaseId, 7L).eq(GdBaseTable::getTableType, 1).last("limit 1").one();
        assertNotNull(free);
        AppOpsController.OpenSessBody ob = new AppOpsController.OpenSessBody();
        ob.setBaseId(7L); ob.setTableId(free.getId()); ob.setMinutes(180); ob.setPlayers(4); ob.setLockerNote("柜#12");
        GdTableSession sess = appOps.openSession(ob).getData();
        assertEquals(0, sess.getStatus());

        // 同桌重复开台拦截
        assertThrows(BizException.class, () -> appOps.openSession(ob));

        AppOpsController.ExtendBody eb = new AppOpsController.ExtendBody();
        eb.setAddMinutes(60);
        sess = appOps.extend(sess.getId(), eb).getData();
        assertEquals(240, sess.getBookedMinutes());

        AppOpsController.TeaBody tb = new AppOpsController.TeaBody();
        tb.setItems(List.of(Map.of("name", "永川秀芽", "price", 48, "qty", 1)));
        sess = appOps.addTea(sess.getId(), tb).getData();
        assertEquals(0, new BigDecimal("48.00").compareTo(sess.getTeaAmount()));

        AppOpsController.SettleBody stb = new AppOpsController.SettleBody();
        stb.setPayMethod("SILVER");
        GdTableSession done = appOps.settle(sess.getId(), stb).getData();
        assertEquals(1, done.getStatus());
        assertEquals("SILVER", done.getPayMethod());

        // 3. 申请企业电子发票 -> 后台审核开票
        GdInvoiceApply invIn = new GdInvoiceApply();
        invIn.setTitleType(2); invIn.setInvoiceTitle("重庆测试有限公司");
        invIn.setTaxNo("91500106MA5U99999X"); invIn.setEmail("bill@test.cn");
        invIn.setAmount(done.getPayAmount());
        GdInvoiceApply inv = appOps.applyInvoice(invIn).getData();
        loginAdmin("finance");
        InvoiceApplyController.AuditBody ab = new InvoiceApplyController.AuditBody();
        ab.setApprove(true); ab.setInvoiceNo("DZ202612060099");
        assertEquals(1, adminInv.audit(inv.getId(), ab).getData().getStatus());
    }

    @Test
    void eventFourWaySplitReconcileMonthlyReportsAndAssessments() {
        // 1. 赛事报名支付 ¥10.01（含不可整除尾差）-> 自动触发 25%×4 四向分账，精确加总 = 10.01
        String ono = "EV-SPLIT-" + System.nanoTime();
        paymentCenter.recordPaid(ono, PaymentCenterService.BIZ_EVENT, 5L, "测试四向分账赛",
                1L, new BigDecimal("10.01"), BigDecimal.ZERO, new BigDecimal("10.01"),
                null, BalanceService.CH_MOCK, null, false, false);
        GdEventSplitLedger l = opsService.recordEventSplit(ono, 5L, "测试四向分账赛", 1L, new BigDecimal("10.01"), "幂等验证");
        BigDecimal sum = l.getPoolAmount().add(l.getChannelAmount()).add(l.getPlatformAmount()).add(l.getOpsAmount());
        assertEquals(0, new BigDecimal("10.01").compareTo(sum));

        // 2. 只读台账防删除 + 前 30% 奖池试算
        loginAdmin("admin");
        assertThrows(BizException.class, () -> adminSplit.remove(List.of(l.getId())));
        Map<String, Object> pool = adminSplit.previewPool(5L, 10).getData();
        assertEquals(3, pool.get("winnerCount")); // ceil(10 * 0.30) = 3

        // 3. 三套账日结对账 + 月结三表 + 首屏 8 数 + 门店 4 项考核
        assertNotNull(adminRec.run(null).getData().getId());
        assertNotNull(adminRec.monthly(null).getData().get("prepaidTable"));
        assertNotNull(adminRec.kpi8().getData().get("matchFillRate"));
        assertFalse(adminRec.runAssessments(null).getData().isEmpty());
    }

    @Test
    void complaintSoDSeparationAndMatchRankRangeGuard() {
        // 1. 投诉工单 + 非超管审裁分离拦截
        loginApp(22L);
        GdComplaint cin = new GdComplaint();
        cin.setTicketType(1); cin.setTitle("测试赛场争议"); cin.setContent("对手未按规定顺序报牌请核实");
        GdComplaint c = appOps.submitComplaint(cin).getData();
        assertNotNull(c.getSlaDeadline());

        loginAdmin("kefu");
        ComplaintController.ReplyBody rb = new ComplaintController.ReplyBody();
        rb.setNote("已联系当值裁判核查");
        adminCmp.reply(c.getId(), rb);
        // 同一非超管账号 kefu 不可既受理又最终裁定！
        ComplaintController.RuleBody ruleB = new ComplaintController.RuleBody();
        ruleB.setAction("WARN"); ruleB.setNote("口头提醒");
        assertThrows(BizException.class, () -> adminCmp.rule(c.getId(), ruleB));

        // 换另一账号 yunying 裁定成功 -> 会员确认归档
        loginAdmin("yunying");
        assertEquals(2, adminCmp.rule(c.getId(), ruleB).getData().getStatus());
        loginApp(22L);
        assertEquals(3, appOps.confirmComplaint(c.getId()).getData().getStatus());

        // 2. 约局 GB-GP 等级区间拦截（设 minRank=5, maxRank=8，rank=1 会员报名被拦截）
        GdMember lowMem = memberService.getById(23L);
        lowMem.setRankLevel(1); memberService.updateById(lowMem);
        GdMatch m = new GdMatch();
        m.setTitle("高阶冲段测试局"); m.setBaseId(7L); m.setStartTime(LocalDateTime.now().plusDays(1));
        m.setMaxPlayers(4); m.setMatchScene(3); m.setFeeSplitMode(1); m.setMinRank(5); m.setMaxRank(8);
        GdMatch created = matchBiz.create(m, 1L);
        assertThrows(BizException.class, () -> matchBiz.join(created.getId(), 23L));
    }
}
