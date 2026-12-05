package com.guandan.biz;

import com.guandan.biz.app.AppComplianceController;
import com.guandan.biz.app.AppHomeController;
import com.guandan.biz.controller.RealAuthController;
import com.guandan.biz.controller.RefundRuleController;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.system.service.ConfigService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * v3.1.1 重庆样板店切换 + 渐进式实名与未成年人消费保护 + 首审灰度开关 + 退款规则 + 211/985 不限次场馆卡集成测试。
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "guandan.storage.type=local",
        "guandan.db.auto-init=false"
})
class V311IntegrationTest {

    @Autowired private AppComplianceController appCompCtrl;
    @Autowired private AppHomeController appHomeCtrl;
    @Autowired private RealAuthController adminRealAuthCtrl;
    @Autowired private RefundRuleController adminRefundRuleCtrl;
    @Autowired private RealAuthComplianceService complianceService;
    @Autowired private PaymentCenterService paymentCenterService;
    @Autowired private CardBizService cardBizService;
    @Autowired private GdCardTypeService cardTypeService;
    @Autowired private GdMemberCardService memberCardService;
    @Autowired private GdBaseTableService baseTableService;
    @Autowired private BalanceService balanceService;
    @Autowired private GdMemberService memberService;
    @Autowired private ConfigService configService;

    @AfterEach
    void clear() {
        SecurityUtils.clear();
        configService.evictAll();
    }

    private void loginApp(long uid) {
        LoginUser u = new LoginUser();
        u.setUserId(uid); u.setUserType(LoginUser.TYPE_APP); u.setUsername("m" + uid); u.setNickname("牌友" + uid);
        SecurityUtils.set(u);
    }

    private void loginAdmin() {
        LoginUser u = new LoginUser();
        u.setUserId(1L); u.setUserType(LoginUser.TYPE_ADMIN); u.setUsername("admin"); u.setNickname("超管");
        SecurityUtils.set(u);
    }

    private static String makeValidIdCard(String area6, String yyyymmdd, String seq3) {
        String p17 = area6 + yyyymmdd + seq3;
        return p17 + RealAuthComplianceService.calcIdCardCheckChar(p17);
    }

    @Test
    void realAuthChecksumAutoApproveRewardAndDuplicateBlock() {
        loginApp(11L);
        int beansBefore = Optional.ofNullable(memberService.getById(11L).getBeans()).orElse(0);

        // 1. 校验位错误的身份证应拦截
        String validId = makeValidIdCard("500106", "19900615", "123");
        String wrongId = validId.substring(0, 17) + (validId.charAt(17) == 'X' ? '1' : 'X');
        AppComplianceController.RealAuthBody bad = new AppComplianceController.RealAuthBody();
        bad.setRealName("张山城"); bad.setIdCard(wrongId);
        assertThrows(BizException.class, () -> appCompCtrl.submitRealAuth(bad));

        // 2. 合法身份证自动通过 + 首次发放 100 掼豆 + 仅存脱敏号不存明文
        AppComplianceController.RealAuthBody ok = new AppComplianceController.RealAuthBody();
        ok.setRealName("张山城"); ok.setIdCard(validId);
        GdMemberRealAuth rec = appCompCtrl.submitRealAuth(ok).getData();
        assertEquals(1, rec.getStatus());
        assertEquals(0, rec.getMinorLevel());
        assertEquals(100, rec.getRewardBeans());
        assertEquals("500106********123" + validId.charAt(17), rec.getIdCardMask());
        assertEquals(beansBefore + 100, memberService.getById(11L).getBeans());

        // 3. 重复提交 & 其他账号冒用同一身份证号均被拦截
        assertThrows(BizException.class, () -> appCompCtrl.submitRealAuth(ok));
        loginApp(13L);
        assertThrows(BizException.class, () -> appCompCtrl.submitRealAuth(ok));

        // 4. 实名台账为只读防篡改，禁止通用删除
        loginAdmin();
        assertThrows(BizException.class, () -> adminRealAuthCtrl.remove(List.of(rec.getId())));
    }

    @Test
    void minorUnder16BlockedFromConsumingAndManualAuditFlow() {
        // 1. 未满 16 岁实名后禁止消费支付
        int minorYear = LocalDate.now().getYear() - 14;
        String minorId = makeValidIdCard("500103", minorYear + "0501", "088");
        loginApp(14L);
        AppComplianceController.RealAuthBody mb = new AppComplianceController.RealAuthBody();
        mb.setRealName("陈少年"); mb.setIdCard(minorId);
        GdMemberRealAuth mrec = appCompCtrl.submitRealAuth(mb).getData();
        assertEquals(2, mrec.getMinorLevel());
        assertThrows(BizException.class, () -> paymentCenterService.recordPaid(
                "TEST-MINOR-" + System.nanoTime(), PaymentCenterService.BIZ_EVENT, 1L, "测试收费赛",
                14L, new BigDecimal("50.00"), BigDecimal.ZERO, new BigDecimal("50.00"), null, 1, null, false, false));

        // 2. 切人工审核模式 -> 提交待审 -> 驳回 -> 再提交 -> 人工通过领 100 豆
        loginAdmin();
        adminRefundRuleCtrl.saveSwitches(Map.of("gd.auth.realname.autoApprove", false));
        loginApp(18L);
        int b18 = Optional.ofNullable(memberService.getById(18L).getBeans()).orElse(0);
        String adultId = makeValidIdCard("500112", "19851120", "321");
        AppComplianceController.RealAuthBody ab = new AppComplianceController.RealAuthBody();
        ab.setRealName("刘两江"); ab.setIdCard(adultId);
        GdMemberRealAuth pending = appCompCtrl.submitRealAuth(ab).getData();
        assertEquals(0, pending.getStatus());

        loginAdmin();
        RealAuthController.AuditBody rej = new RealAuthController.AuditBody();
        rej.setApprove(false); rej.setRemark("证件模糊");
        adminRealAuthCtrl.audit(pending.getId(), rej);
        assertEquals(0, memberService.getById(18L).getRealAuthStatus());
        assertEquals(b18, memberService.getById(18L).getBeans());

        loginApp(18L);
        GdMemberRealAuth pending2 = appCompCtrl.submitRealAuth(ab).getData();
        loginAdmin();
        RealAuthController.AuditBody pass = new RealAuthController.AuditBody();
        pass.setApprove(true); pass.setRemark("核验无误");
        adminRealAuthCtrl.audit(pending2.getId(), pass);
        assertEquals(1, memberService.getById(18L).getRealAuthStatus());
        assertEquals(b18 + 100, memberService.getById(18L).getBeans());
    }

    @Test
    @SuppressWarnings("unchecked")
    void auditModeHidesModulesChongqingFlagshipAndUnlimitedCards() {
        // 1. 首页默认展示重庆市 + 两江东方蔚莱旗舰店排首位 + 主标准 GB-GP-18
        Map<String, Object> home = appHomeCtrl.home(null, null, null).getData();
        assertEquals("重庆市", home.get("activeCity"));
        assertEquals("GB-GP-18", home.get("rankStandard"));
        GdBase nearest = (GdBase) home.get("nearestBase");
        assertNotNull(nearest);
        assertTrue(nearest.getName().contains("东方蔚莱旗舰店"));

        // 2. 开启 mp.audit.mode 后，非核心模块（forum/im/shop/promo/coach）全部自动隐藏
        loginAdmin();
        adminRefundRuleCtrl.saveSwitches(Map.of("mp.audit.mode", true));
        Map<String, Object> pub = appCompCtrl.publicProfile().getData();
        assertEquals(Boolean.TRUE, pub.get("auditMode"));
        Map<String, Boolean> mods = (Map<String, Boolean>) pub.get("modules");
        assertEquals(Boolean.FALSE, mods.get("forum"));
        assertEquals(Boolean.FALSE, mods.get("im"));
        assertEquals(Boolean.FALSE, mods.get("shop"));
        assertEquals(Boolean.FALSE, mods.get("promo"));
        assertEquals(Boolean.FALSE, mods.get("coach"));
        assertTrue(((List<?>) pub.get("refundRules")).size() >= 6);

        // 3. 211 月卡 / 985 年卡 BP 不限次口径校验 + 核销不扣减 remainTimes
        GdCardType c985 = cardTypeService.getById(1L);
        GdCardType c211 = cardTypeService.getById(2L);
        assertEquals(1, c985.getUnlimitedFlag());
        assertEquals(365, c985.getValidDays());
        assertEquals(1, c211.getUnlimitedFlag());
        assertEquals(30, c211.getValidDays());

        GdCardOrder co = new GdCardOrder();
        co.setId(999001L); co.setMemberId(19L); co.setCardTypeId(2L);
        co.setCardName(c211.getName()); co.setBaseId(7L);
        GdMemberCard issued = cardBizService.issueCard(co);
        assertEquals(1, issued.getUnlimitedFlag());
        int remainBefore = issued.getRemainTimes();
        cardBizService.verifyCard(issued.getId(), 1, 1, 7L, "店长", "BP月卡不限次测试");
        assertEquals(remainBefore, memberCardService.getById(issued.getId()).getRemainTimes());

        // 4. v3.1.2：不限次卡禁止手动调次 + BalanceService 0.001 舍入后判零拦截 + 两江旗舰店 24 张赛台/包间
        assertThrows(BizException.class, () -> cardBizService.adjustTimes(issued.getId(), -1, "测试"));
        assertThrows(BizException.class, () -> balanceService.change(19L, new BigDecimal("0.001"), 1, "ZERO-TEST", "精度拦截"));
        long cq7Tables = baseTableService.lambdaQuery().eq(GdBaseTable::getBaseId, 7L).count();
        assertEquals(24L, cq7Tables);
    }
}
