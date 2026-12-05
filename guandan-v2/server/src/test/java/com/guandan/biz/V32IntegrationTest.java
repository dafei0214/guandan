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
    @Autowired private TableSessionController adminSess;
    @Autowired private EventSplitController adminSplit;
    @Autowired private ReconcileController adminRec;
    @Autowired private InvoiceApplyController adminInv;
    @Autowired private ComplaintController adminCmp;
    @Autowired private GdTableSessionService sessionService;
    @Autowired private GdDailyReconcileService reconcileService;
    @Autowired private com.guandan.framework.storage.StorageService storageService;
    @Autowired private com.guandan.job.task.GdTask gdTask;
    @Autowired private PromoRuleController promoRuleController;
    @Autowired private AgentController agentController;
    @Autowired private PromoBizService promoBizService;
    @Autowired private com.guandan.biz.app.AppShopController appShop;
    @Autowired private com.guandan.biz.app.AppHomeController appHome;
    @Autowired private com.guandan.biz.app.AppMatchController appMatch;
    @Autowired private com.guandan.biz.app.AppV25Controller appV25;
    @Autowired private com.guandan.biz.app.AppCoachController appCoach;
    @Autowired private MerchantService merchantService;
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

    @Test
    void vipDowngradeGuardSessionCancelAndInvoiceDedup() {
        loginApp(20L);
        beanService.change(20L, 4000, BeanService.S_ADJUST, "TEST", 0L, "测试充值豆");
        AppOpsController.BuyVipBody black = new AppOpsController.BuyVipBody();
        black.setPlanCode("BLACK"); black.setPayChannel(BalanceService.CH_MOCK);
        appOps.buyVip(black);

        // 有效黑金卡禁止被轻享卡或 2000 豆掼友卡覆盖降级
        AppOpsController.BuyVipBody lite = new AppOpsController.BuyVipBody();
        lite.setPlanCode("LITE"); lite.setPayChannel(BalanceService.CH_MOCK);
        assertThrows(BizException.class, () -> appOps.buyVip(lite));
        AppOpsController.BuyVipBody friend = new AppOpsController.BuyVipBody();
        friend.setPlanCode("FRIEND"); friend.setMonths(1);
        assertThrows(BizException.class, () -> appOps.renewByBeans(friend));

        // 开台 -> 零元/非法茶水拦截 -> 空台自助取消 -> 同桌重开 -> 点茶后禁止自助取消
        GdBaseTable free = tableService.lambdaQuery().eq(GdBaseTable::getBaseId, 7L).eq(GdBaseTable::getTableType, 1).last("limit 1").one();
        AppOpsController.OpenSessBody ob = new AppOpsController.OpenSessBody();
        ob.setBaseId(7L); ob.setTableId(free.getId()); ob.setMinutes(180); ob.setPlayers(4);
        GdTableSession s1 = appOps.openSession(ob).getData();

        AppOpsController.TeaBody badTea = new AppOpsController.TeaBody();
        badTea.setItems(List.of(Map.of("name", "恶意零元茶", "price", 0, "qty", 1)));
        assertThrows(BizException.class, () -> appOps.addTea(s1.getId(), badTea));
        AppOpsController.TeaBody nanTea = new AppOpsController.TeaBody();
        nanTea.setItems(List.of(Map.of("name", "非法数字", "price", "abc", "qty", 1)));
        assertThrows(BizException.class, () -> appOps.addTea(s1.getId(), nanTea));

        assertEquals(2, appOps.cancelSession(s1.getId()).getData().getStatus());
        GdTableSession s2 = appOps.openSession(ob).getData();
        AppOpsController.TeaBody okTea = new AppOpsController.TeaBody();
        okTea.setItems(List.of(Map.of("name", "老鹰茶", "price", 32, "qty", 1)));
        appOps.addTea(s2.getId(), okTea);
        assertThrows(BizException.class, () -> appOps.cancelSession(s2.getId()));

        // 电子发票：非法邮箱拦截 + 同订单号防重开
        GdInvoiceApply inv = new GdInvoiceApply();
        inv.setTitleType(1); inv.setInvoiceTitle("张三"); inv.setEmail("bad@"); inv.setAmount(new BigDecimal("100"));
        assertThrows(BizException.class, () -> appOps.applyInvoice(inv));
        inv.setEmail("zs@example.com"); inv.setOrderNos("ORD-DUP-001, ORD-DUP-002");
        assertNotNull(appOps.applyInvoice(inv).getData().getId());
        GdInvoiceApply dup = new GdInvoiceApply();
        dup.setTitleType(1); dup.setInvoiceTitle("张三"); dup.setEmail("zs@example.com");
        dup.setAmount(new BigDecimal("50")); dup.setOrderNos("ORD-DUP-002");
        assertThrows(BizException.class, () -> appOps.applyInvoice(dup));
    }

    @Test
    void sessionCrossBaseScopeReadOnlyAndStorageTraversalGuards() {
        GdTableSession base7Seed = sessionService.lambdaQuery().eq(GdTableSession::getBaseId, 7L).eq(GdTableSession::getStatus, 0).last("limit 1").one();
        assertNotNull(base7Seed);

        // 基地 1 馆长账号严禁跨馆续时/结账/取消基地 7 开台单，且台账只读禁删改
        LoginUser owner = new LoginUser();
        owner.setUserId(4L); owner.setUserType(LoginUser.TYPE_ADMIN); owner.setUsername("baseowner"); owner.setBaseId(1L);
        SecurityUtils.set(owner);
        assertThrows(BizException.class, () -> adminSess.extend(base7Seed.getId(), Map.of("addMinutes", 60)));
        assertThrows(BizException.class, () -> adminSess.settle(base7Seed.getId(), Map.of("payMethod", "MOCK_WX")));
        assertThrows(BizException.class, () -> adminSess.cancel(base7Seed.getId()));
        assertThrows(BizException.class, () -> adminSess.remove(List.of(base7Seed.getId())));

        // 本地/对象存储路径穿越拦截
        assertThrows(BizException.class, () -> storageService.sanitizeObjectName("../etc/passwd"));
        assertThrows(BizException.class, () -> storageService.sanitizeObjectName("/abs/path.png"));
        assertThrows(BizException.class, () -> storageService.sanitizeObjectName("2026\\a.png"));
        assertThrows(BizException.class, () -> storageService.sanitizeObjectName("a\0.png"));
        assertEquals("2026/12/06/ok.png", storageService.sanitizeObjectName("2026/12/06/ok.png"));
    }

    @Test
    void reconcileSoDCheckComplaintStateMachineSqlAggregateAndJobs() {
        loginAdmin("finance");
        assertThrows(BizException.class, () -> adminRec.run("2026-99-99"));
        assertThrows(BizException.class, () -> adminRec.monthly("2026-13"));

        // 构造一条 finance 创建的异常对账单 -> 本人核销被审资分离拦截 -> yunying 核销成功且保留原始差异信息
        GdDailyReconcile rec = adminRec.run("2026-12-01").getData();
        rec.setStatus(1); rec.setAlertMsg("原始差异 ¥12.34"); rec.setCreateBy("finance");
        reconcileService.updateById(rec);
        assertThrows(BizException.class, () -> adminRec.check(rec.getId(), Map.of("note", "自审")));
        loginAdmin("yunying");
        GdDailyReconcile checked = adminRec.check(rec.getId(), Map.of("note", "已核对银行回单")).getData();
        assertEquals(2, checked.getStatus());
        assertTrue(checked.getAlertMsg().contains("原始差异 ¥12.34"));
        assertTrue(checked.getAlertMsg().contains("已核对银行回单"));

        // 投诉状态机：未裁定不可归档 / 非法动作拦截 / 已裁定不可重裁或重复响应
        loginApp(22L);
        GdComplaint cin = new GdComplaint();
        cin.setTicketType(3); cin.setTargetType("BASE"); cin.setTargetId(7L);
        cin.setTitle("状态机测试"); cin.setContent("测试状态机严格流转校验");
        GdComplaint c = appOps.submitComplaint(cin).getData();
        assertThrows(BizException.class, () -> appOps.confirmComplaint(c.getId()));
        loginAdmin("yunying");
        ComplaintController.RuleBody badAct = new ComplaintController.RuleBody();
        badAct.setAction("INVALID_ACT"); badAct.setNote("x");
        assertThrows(BizException.class, () -> adminCmp.rule(c.getId(), badAct));
        ComplaintController.RuleBody okAct = new ComplaintController.RuleBody();
        okAct.setAction("WARN"); okAct.setNote("口头提醒");
        adminCmp.rule(c.getId(), okAct);
        assertThrows(BizException.class, () -> adminCmp.rule(c.getId(), okAct));
        ComplaintController.ReplyBody rep = new ComplaintController.ReplyBody();
        rep.setNote("迟到的回复");
        assertThrows(BizException.class, () -> adminCmp.reply(c.getId(), rep));

        // PaymentCenter SQL GROUP BY 聚合一致性 & GdTask 新任务可执行
        Map<String, Object> agg = paymentCenter.reconcile(null, null);
        assertEquals(7, ((List<?>) agg.get("byBiz")).size());
        assertEquals(4, ((List<?>) agg.get("byChannel")).size());
        assertEquals(0, ((BigDecimal) agg.get("totalPaid")).subtract((BigDecimal) agg.get("totalRefund"))
                .compareTo((BigDecimal) agg.get("netAmount")));
        assertTrue(gdTask.dailyReconcile().contains("对账日期"));
        assertTrue(gdTask.matchLifecycle().contains("自动取消"));
    }

    @Test
    void promoRuleValidationReportSqlAndAgentBatchFill() {
        loginAdmin("admin");
        GdPromoRule bad = new GdPromoRule();
        bad.setVersion("V-BAD-1"); bad.setName("非法比例规则");
        bad.setMemberOrderRate(new BigDecimal("120.00"));
        assertThrows(BizException.class, () -> promoRuleController.add(bad));

        GdPromoRule neg = new GdPromoRule();
        neg.setVersion("V-BAD-2"); neg.setName("负数豆规则");
        neg.setNewUserBeans(-5);
        assertThrows(BizException.class, () -> promoRuleController.add(neg));

        // 空豆数/费率自动兜底为 0，杜绝支付事件 NPE 回滚
        GdPromoRule ok = new GdPromoRule();
        ok.setVersion("V-OK-" + System.nanoTime()); ok.setName("草稿规则");
        GdPromoRule saved = promoRuleController.add(ok).getData();
        assertEquals(0, saved.getNewUserBeans());
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getMemberOrderRate()));
        assertEquals(7, saved.getSettleDays());

        // SQL GROUP BY 报表与批量代理填充
        Map<String, Object> rpt = promoBizService.report();
        assertNotNull(rpt.get("funnel"));
        assertNotNull(rpt.get("agentRank"));
        assertNotNull(rpt.get("byRole"));
        assertEquals(200, agentController.page(Map.of("pageNum", "1", "pageSize", "10")).getCode());
        assertEquals(200, agentController.l1Options().getCode());
    }

    @Test
    void shopConfigBatchCartMerchantStockAndPrivacyMasking() {
        // 1. 轻量商城配置接口
        Map<String, Object> cfg = appShop.config().getData();
        assertNotNull(cfg.get("freeFreight"));
        assertNotNull(cfg.get("freight"));

        // 2. 商家禁止负库存商品
        GdMerchantGoods badG = new GdMerchantGoods();
        badG.setName("测试负库存"); badG.setPrice(new BigDecimal("19.90")); badG.setStock(-1);
        assertThrows(BizException.class, () -> merchantService.saveGoods(3L, badG));

        // 3. 排行榜与约局详情严格遵循个人隐私开关（RECORDS + BASIC）
        GdMember m1 = memberService.getById(1L);
        m1.setPrivacyFlags(PrivacyService.PHONE | PrivacyService.RECORDS | PrivacyService.BASIC);
        memberService.updateById(m1);

        // 游客视角看排行榜：member#1 的 rankLevel / points / city 被脱敏为 null
        SecurityUtils.clear();
        @SuppressWarnings("unchecked")
        List<GdMember> rankList = (List<GdMember>) appHome.ranking("points").getData().get("list");
        rankList.stream().filter(x -> Long.valueOf(1L).equals(x.getId())).findFirst().ifPresent(x -> {
            assertNull(x.getRankLevel());
            assertNull(x.getPoints());
            assertNull(x.getCity());
        });

        // 俱乐部主页三维榜与陪打列表隐私脱敏不抛 NPE（含 pageSize 上限截断）
        assertEquals(200, appV25.orgDetail(1L).getCode());
        assertEquals(200, appCoach.list(null, null, null, "rating", 1, 200).getCode());

        // 约局列表非法日期友好抛 BizException
        assertThrows(BizException.class, () -> appMatch.list(1, 10, "bad-date", null, null, null));

        // 批量勾选购物车接口（空购物车幂等返回 200）
        loginApp(25L);
        com.guandan.biz.app.AppShopController.CartBody cb = new com.guandan.biz.app.AppShopController.CartBody();
        cb.setChecked(0);
        assertEquals(200, appShop.checkAllCart(cb).getCode());
    }

    @Test
    void uploadFileMagicBytesValidation() {
        byte[] png = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A};
        byte[] jpg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
        byte[] pdf = "%PDF-1.7".getBytes();
        byte[] html = "<html><script>alert(1)</script></html>".getBytes();
        byte[] zip = new byte[]{0x50, 0x4B, 0x03, 0x04};
        assertTrue(com.guandan.system.controller.FileController.matchesMagicBytes("png", png, png.length));
        assertTrue(com.guandan.system.controller.FileController.matchesMagicBytes("jpg", jpg, jpg.length));
        assertTrue(com.guandan.system.controller.FileController.matchesMagicBytes("pdf", pdf, pdf.length));
        assertTrue(com.guandan.system.controller.FileController.matchesMagicBytes("docx", zip, zip.length));
        assertFalse(com.guandan.system.controller.FileController.matchesMagicBytes("png", html, html.length));
        assertFalse(com.guandan.system.controller.FileController.matchesMagicBytes("jpg", html, html.length));
        assertFalse(com.guandan.system.controller.FileController.matchesMagicBytes("pdf", html, html.length));
        assertFalse(com.guandan.system.controller.FileController.matchesMagicBytes("xlsx", html, html.length));
        assertFalse(com.guandan.system.controller.FileController.matchesMagicBytes("exe", html, html.length));
    }
}
