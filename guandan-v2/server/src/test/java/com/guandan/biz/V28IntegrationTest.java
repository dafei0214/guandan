package com.guandan.biz;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.app.AppAuthController;
import com.guandan.biz.controller.*;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * v2.8 全量集成测试：免实名短信/微信注册、隐私脱敏、统一支付事件中心、两级代理与分享推广（掼豆）
 * 全部 @Transactional 自动回滚，不污染演示库。
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "guandan.storage.type=local",
        "guandan.db.auto-init=false"
})
class V28IntegrationTest {

    @Autowired private AppAuthController appAuthController;
    @Autowired private GdMemberService memberService;
    @Autowired private SocialService socialService;
    @Autowired private PaymentCenterService paymentCenter;
    @Autowired private GdPaymentOrderService paymentOrderService;
    @Autowired private PromoBizService promoBizService;
    @Autowired private GdPromoRelationService relationService;
    @Autowired private GdPromoRewardService rewardService;
    @Autowired private GdPromoRiskService riskService;
    @Autowired private GdAgentService agentService;
    @Autowired private BalanceService balanceService;
    @Autowired private BeanService beanService;
    @Autowired private CardBizService cardBizService;

    @Autowired private AgentController agentController;
    @Autowired private AgentApplyController agentApplyController;
    @Autowired private PromoRelationController promoRelationController;
    @Autowired private PromoRuleController promoRuleController;
    @Autowired private PromoRewardController promoRewardController;
    @Autowired private PromoRiskController promoRiskController;
    @Autowired private PromoReportController promoReportController;
    @Autowired private PaymentOrderController paymentOrderController;

    @AfterEach
    void cleanup() {
        SecurityUtils.clear();
    }

    private void mockAdmin() {
        LoginUser lu = new LoginUser();
        lu.setUserType(LoginUser.TYPE_ADMIN);
        lu.setUserId(1L);
        lu.setUsername("admin");
        lu.setNickname("admin");
        lu.setRoles(Set.of("admin"));
        lu.setPerms(Set.of("*:*:*"));
        SecurityUtils.set(lu);
    }

    @Test
    void testSmsAndWxPhoneRegisterNoRealNameAndMerge() {
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("10.0.0.88");
        GdMember inviter = memberService.getById(2L); // 二级代理（上级为 1）

        // 1. 短信验证码发送（mock 返回 6 位 demoCode）+ 免密免实名注册
        AppAuthController.LoginBody sendReq = new AppAuthController.LoginBody();
        sendReq.setPhone("13999880001");
        R<Map<String, Object>> sent = appAuthController.sendSms(sendReq);
        assertEquals(200, sent.getCode());
        String demoCode = (String) sent.getData().get("demoCode");
        assertNotNull(demoCode);
        assertEquals(6, demoCode.length());

        AppAuthController.LoginBody loginReq = new AppAuthController.LoginBody();
        loginReq.setPhone("13999880001");
        loginReq.setSmsCode(demoCode);
        loginReq.setInviteCode(inviter.getInviteCode());
        loginReq.setChannelCode("NJ-QH01");
        R<Map<String, Object>> reg = appAuthController.smsLogin(loginReq, req);
        assertEquals(200, reg.getCode());
        assertEquals(Boolean.TRUE, reg.getData().get("isNew"));

        GdMember m = memberService.getOne(new LambdaQueryWrapper<GdMember>().eq(GdMember::getPhone, "13999880001"));
        assertNotNull(m);
        assertNull(m.getRealName(), "免实名注册不要求真实姓名");
        assertEquals(2, m.getRegisterType(), "短信验证码注册方式=2");
        assertEquals(PrivacyService.DEFAULT_FLAGS, m.getPrivacyFlags(), "默认隐藏手机号");
        assertTrue(m.getBeans() >= 20, "受邀新人应即时获得 20 掼豆");

        // 归属链验证：直属=2(L2)，L2=2，L1=1
        GdPromoRelation rel = relationService.getOne(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getMemberId, m.getId()));
        assertNotNull(rel);
        assertEquals(2L, rel.getPromoterId());
        assertEquals(2L, rel.getAgentL2Id());
        assertEquals(1L, rel.getAgentL1Id());

        // 2. 微信手机号模拟授权合并同手机号老账号（写入 openid，不重复建号）
        AppAuthController.LoginBody wxMerge = new AppAuthController.LoginBody();
        wxMerge.setPhone("13999880001");
        wxMerge.setWxOpenid("wx_openid_merge_001");
        R<Map<String, Object>> merged = appAuthController.wxPhoneLogin(wxMerge, req);
        assertEquals(Boolean.FALSE, merged.getData().get("isNew"));
        assertEquals("wx_openid_merge_001", memberService.getById(m.getId()).getWxOpenid());

        // 3. 微信手机号模拟授权新注册（registerType=3）
        AppAuthController.LoginBody wxNew = new AppAuthController.LoginBody();
        wxNew.setPhone("13999880002");
        wxNew.setNickname("微信新牌友");
        R<Map<String, Object>> created = appAuthController.wxPhoneLogin(wxNew, req);
        assertEquals(Boolean.TRUE, created.getData().get("isNew"));
        GdMember m2 = memberService.getOne(new LambdaQueryWrapper<GdMember>().eq(GdMember::getPhone, "13999880002"));
        assertEquals(3, m2.getRegisterType());
        assertEquals("微信新牌友", m2.getNickname());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testPrivacyMaskingOnSocialProfile() {
        // 会员 13 开启隐藏手机号(1) + 隐藏战绩(2) + 隐藏基本资料(8) = 11
        GdMember u = new GdMember();
        u.setId(13L);
        u.setPrivacyFlags(PrivacyService.PHONE | PrivacyService.RECORDS | PrivacyService.BASIC);
        memberService.updateById(u);

        // 他人视角：战绩、段位、积分、信用分、城市均隐藏
        Map<String, Object> other = socialService.profile(13L, 1L);
        assertEquals(Boolean.TRUE, other.get("recordsHidden"));
        assertEquals(Boolean.TRUE, other.get("basicHidden"));
        assertNull(other.get("record"));
        Map<String, Object> om = (Map<String, Object>) other.get("member");
        assertNull(om.get("rankLevel"));
        assertNull(om.get("points"));
        assertNull(om.get("creditScore"));
        assertNull(om.get("city"));
        assertTrue(String.valueOf(om.get("phone")).contains("****"));

        // 本人视角：全部可见
        Map<String, Object> self = socialService.profile(13L, 13L);
        assertEquals(Boolean.FALSE, self.get("recordsHidden"));
        assertNotNull(self.get("record"));
        Map<String, Object> sm = (Map<String, Object>) self.get("member");
        assertNotNull(sm.get("rankLevel"));
    }

    @Test
    void testTwoLevelPromoCapExamplesSettleAndNegativeClawback() {
        // 构造 §5.2 例 1：二级代理 B(2, 上级 A=1) 名下普通会员 C(20) 邀请新人 E
        GdMember memberC = memberService.getById(20L);
        GdMember e = new GdMember();
        e.setPhone("13999880011"); e.setNickname("新人E"); e.setInviteCode("TESTE001");
        e.setRankLevel(1); e.setPoints(0); e.setBeans(0); e.setStatus(0); e.setRegisterType(2); e.setPrivacyFlags(1);
        memberService.save(e);
        promoBizService.bindOnRegister(e.getId(), memberC.getInviteCode(), null, "link", "10.0.0.1");

        // E 首单实付 ¥200 → C 得 50+10=60 豆，B 得 20+6=26 豆，A 不再拿（0 豆，严格最多 2 个受益人！）
        String ord1 = "TEST_ORD_E_1";
        paymentCenter.recordPaid(ord1, PaymentCenterService.BIZ_SHOP, 901L, "测试商城首单", e.getId(),
                new BigDecimal("200.00"), BigDecimal.ZERO, new BigDecimal("200.00"), null, 1, "TX_" + ord1, false, true);

        List<GdPromoReward> r1 = rewardService.list(new LambdaQueryWrapper<GdPromoReward>().eq(GdPromoReward::getOrderNo, ord1));
        assertEquals(2, r1.size(), "最多 2 个受益人（C 与 B，A 不再拿）");
        assertEquals(60, r1.stream().filter(x -> x.getBeneficiaryId().equals(20L)).findFirst().orElseThrow().getBeans());
        assertEquals(26, r1.stream().filter(x -> x.getBeneficiaryId().equals(2L)).findFirst().orElseThrow().getBeans());
        assertTrue(r1.stream().noneMatch(x -> x.getBeneficiaryId().equals(1L)), "一级代理 A 不得穿透拿第三份");

        // 构造 §5.2 例 2：二级代理 B(2) 直接邀请新人 F
        GdMember memberB = memberService.getById(2L);
        GdMember f = new GdMember();
        f.setPhone("13999880012"); f.setNickname("新人F"); f.setInviteCode("TESTF001");
        f.setRankLevel(1); f.setPoints(0); f.setBeans(0); f.setStatus(0); f.setRegisterType(2); f.setPrivacyFlags(1);
        memberService.save(f);
        promoBizService.bindOnRegister(f.getId(), memberB.getInviteCode(), null, "link", "10.0.0.2");

        // 储值充值 ¥300 绝不产生推广奖励（防重复计算）
        GdRechargeOrder ro = balanceService.createRecharge(f.getId(), null, new BigDecimal("300.00"));
        balanceService.rechargePaid(ro.getOrderNo(), f.getId(), 1, "TX_R_" + ro.getOrderNo());
        assertEquals(0, rewardService.count(new LambdaQueryWrapper<GdPromoReward>().eq(GdPromoReward::getOrderNo, "P" + ro.getOrderNo())), "储值充值不发推广奖励");
        assertNotNull(paymentOrderService.getOne(new LambdaQueryWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, "P" + ro.getOrderNo())));

        // 线下收款默认不计入推广奖励（gd.promo.offlineCount=0）
        String offOrd = "TEST_OFF_F";
        paymentCenter.recordPaid(offOrd, PaymentCenterService.BIZ_TABLE_FEE, 902L, "线下台费", f.getId(),
                new BigDecimal("100.00"), BigDecimal.ZERO, new BigDecimal("100.00"), null, 3, "TX_" + offOrd, true, true);
        assertEquals(0, rewardService.count(new LambdaQueryWrapper<GdPromoReward>().eq(GdPromoReward::getOrderNo, offOrd)));

        // F 首单实付 ¥200 → B 得 80+20=100 豆，A 得 20+6=26 豆
        String ord2 = "TEST_ORD_F_1";
        paymentCenter.recordPaid(ord2, PaymentCenterService.BIZ_CARD, 903L, "测试开卡首单", f.getId(),
                new BigDecimal("200.00"), BigDecimal.ZERO, new BigDecimal("200.00"), null, 4, "TX_" + ord2, false, true);
        List<GdPromoReward> r2 = rewardService.list(new LambdaQueryWrapper<GdPromoReward>().eq(GdPromoReward::getOrderNo, ord2));
        assertEquals(2, r2.size());
        assertEquals(100, r2.stream().filter(x -> x.getBeneficiaryId().equals(2L)).findFirst().orElseThrow().getBeans());
        assertEquals(26, r2.stream().filter(x -> x.getBeneficiaryId().equals(1L)).findFirst().orElseThrow().getBeans());

        // F 第二单（复购）实付 ¥200 → B 得 20 豆，A 得 6 豆（无首单固定奖）
        String ord3 = "TEST_ORD_F_2";
        paymentCenter.recordPaid(ord3, PaymentCenterService.BIZ_SHOP, 904L, "测试复购", f.getId(),
                new BigDecimal("200.00"), BigDecimal.ZERO, new BigDecimal("200.00"), null, 1, "TX_" + ord3, false, true);
        List<GdPromoReward> r3 = rewardService.list(new LambdaQueryWrapper<GdPromoReward>().eq(GdPromoReward::getOrderNo, ord3));
        assertEquals(20, r3.stream().filter(x -> x.getBeneficiaryId().equals(2L)).findFirst().orElseThrow().getBeans());
        assertEquals(6, r3.stream().filter(x -> x.getBeneficiaryId().equals(1L)).findFirst().orElseThrow().getBeans());

        // 大额单笔上限校验（orderCap=200）
        String ordBig = "TEST_ORD_F_BIG";
        paymentCenter.recordPaid(ordBig, PaymentCenterService.BIZ_SHOP, 905L, "大额团购", f.getId(),
                new BigDecimal("5000.00"), BigDecimal.ZERO, new BigDecimal("5000.00"), null, 1, "TX_" + ordBig, false, true);
        GdPromoReward bigB = rewardService.getOne(new LambdaQueryWrapper<GdPromoReward>().eq(GdPromoReward::getOrderNo, ordBig).eq(GdPromoReward::getBeneficiaryId, 2L));
        assertEquals(200, bigB.getBeans(), "单笔每人奖励受 orderCap=200 封顶");

        // 结算 ord2 给 B(100豆) → 把 B 的掼豆花光到 10 → 触发退款冲回 → 余额允许记成负数（10 - 100 = -90）
        GdPromoReward rwB = r2.stream().filter(x -> x.getBeneficiaryId().equals(2L)).findFirst().orElseThrow();
        promoBizService.settleSingle(rwB.getId());
        int curBeans = beanService.beans(2L);
        if (curBeans > 10) beanService.change(2L, -(curBeans - 10), BeanService.S_EXCHANGE, null, null, "模拟兑券花掉");
        assertEquals(10, beanService.beans(2L));
        paymentCenter.recordRefund(ord2, "测试售后退款");
        assertEquals(-90, beanService.beans(2L), "已入账奖励退款冲回余额不足应记为负数");
        assertEquals(PromoBizService.RW_REVERSED, rewardService.getById(rwB.getId()).getStatus());
        // A 的待入账奖励也应直接取消（status=2）
        GdPromoReward rwA = r2.stream().filter(x -> x.getBeneficiaryId().equals(1L)).findFirst().orElseThrow();
        assertEquals(PromoBizService.RW_REVERSED, rewardService.getById(rwA.getId()).getStatus());
    }

    @Test
    void testRiskCycleCityExclusiveQuitTransferAndAdminApis() {
        // 1. 自邀与成环拦截并记入风控
        long riskBefore = riskService.count();
        assertThrows(BizException.class, () -> promoBizService.rebindRelation(20L, 20L, "测试自邀", "admin"));
        // 20 的推广人是 2，若把 2 改绑给 20 会形成环
        assertThrows(BizException.class, () -> promoBizService.rebindRelation(2L, 20L, "测试成环", "admin"));
        assertTrue(riskService.count() >= riskBefore + 2, "自邀与成环均应写入 gd_promo_risk");

        // 2. 城市独家保护（南京市已有一级代理 #1）
        assertThrows(BizException.class, () -> promoBizService.checkCityExclusive("南京市", null));

        // 3. 二级代理 #3 (member=2, 上级 #1 member=1) 解约并转给上级
        int moved = promoBizService.quitAgent(3L, "parent", "测试解约");
        assertTrue(moved >= 1);
        assertEquals(PromoBizService.AG_QUIT, agentService.getById(3L).getStatus());
        GdPromoRelation rel20 = relationService.getOne(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getMemberId, 20L));
        assertNull(rel20.getAgentL2Id());
        assertEquals(1L, rel20.getAgentL1Id());

        // 4. CardBizService 支付成功自动写入统一支付流水
        GdCardOrder co = cardBizService.createOrder(15L, 1L, 1L);
        cardBizService.paySuccess(co.getOrderNo(), 1, "MOCK_CARD_" + co.getOrderNo());
        assertNotNull(paymentOrderService.getOne(new LambdaQueryWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, "P" + co.getOrderNo())));

        // 5. 全部 7 个后台推广控制器 + 对账接口返回 200
        mockAdmin();
        Map<String, String> q = new HashMap<>();
        assertEquals(200, agentController.page(q).getCode());
        assertEquals(200, agentApplyController.page(q).getCode());
        assertEquals(200, promoRelationController.page(q).getCode());
        assertEquals(200, promoRuleController.page(q).getCode());
        assertEquals(200, promoRewardController.page(q).getCode());
        assertEquals(200, promoRiskController.page(q).getCode());
        assertEquals(200, promoReportController.summary().getCode());
        R<Map<String, Object>> rec = paymentOrderController.reconcile(null, null);
        assertEquals(200, rec.getCode());
        assertEquals(7, ((List<?>) rec.getData().get("byBiz")).size());
    }
}
