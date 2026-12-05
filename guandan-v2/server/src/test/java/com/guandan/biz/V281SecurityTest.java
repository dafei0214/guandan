package com.guandan.biz;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.app.*;
import com.guandan.biz.controller.*;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.GdEventSignupMapper;
import com.guandan.biz.mapper.GdMemberCouponMapper;
import com.guandan.biz.mapper.GdPaymentOrderMapper;
import com.guandan.biz.service.*;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.RedisCache;
import com.guandan.framework.auth.*;
import com.guandan.system.controller.AuthController;
import com.guandan.system.controller.MonitorController;
import com.guandan.system.controller.UserController;
import com.guandan.system.entity.SysConfig;
import com.guandan.system.entity.SysUser;
import com.guandan.system.mapper.SysConfigMapper;
import com.guandan.system.service.ConfigService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * v2.8.1 安全加固回归测试（覆盖 6 项 P0 高危漏洞修复）。
 * 全部 @Transactional 自动回滚，@AfterEach 清理测试期临时 Redis 键与配置缓存。
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "guandan.storage.type=local",
        "guandan.db.auto-init=false"
})
class V281SecurityTest {

    @Autowired private AuthInterceptor authInterceptor;
    @Autowired private AuthController authController;
    @Autowired private TokenService tokenService;
    @Autowired private MonitorController monitorController;
    @Autowired private UserController userController;
    @Autowired private AppAuthController appAuthController;
    @Autowired private AppEventController appEventController;
    @Autowired private AppWalletController appWalletController;
    @Autowired private AppShopController appShopController;
    @Autowired private AppCoachController appCoachController;
    @Autowired private AppMallController appMallController;
    @Autowired private AppBookingController appBookingController;
    @Autowired private AppV25Controller appV25Controller;
    @Autowired private AppMineController appMineController;
    @Autowired private PaymentGuard paymentGuard;
    @Autowired private PaymentOrderController paymentOrderController;
    @Autowired private PromoRewardController promoRewardController;
    @Autowired private PromoRelationController promoRelationController;
    @Autowired private MemberController memberController;
    @Autowired private GdMemberService memberService;
    @Autowired private GdCardOrderService cardOrderService;
    @Autowired private V25BizService v25BizService;
    @Autowired private PaymentCenterService paymentCenter;
    @Autowired private CouponBizService couponBizService;
    @Autowired private GdPaymentOrderMapper payOrderMapper;
    @Autowired private GdEventSignupMapper signupMapper;
    @Autowired private GdMemberCouponMapper memberCouponMapper;
    @Autowired private SysConfigMapper sysConfigMapper;
    @Autowired private ConfigService configService;
    @Autowired private RedisCache redisCache;

    private final List<String> createdTokens = new ArrayList<>();
    private final List<String> redisKeysToClean = new ArrayList<>();

    @AfterEach
    void cleanup() {
        SecurityUtils.clear();
        RequestContextHolder.resetRequestAttributes();
        createdTokens.forEach(tokenService::remove);
        createdTokens.clear();
        redisKeysToClean.forEach(redisCache::delete);
        redisKeysToClean.clear();
        configService.evict("gd.pay.mock");
        configService.evict("gd.sms.mock");
        configService.evict("gd.wx.login.mock");
        configService.evict("gd.sms.ipHourLimit");
    }

    private void setConfig(String key, String value) {
        sysConfigMapper.update(null, new LambdaUpdateWrapper<SysConfig>()
                .eq(SysConfig::getConfigKey, key)
                .set(SysConfig::getConfigValue, value));
        configService.evict(key);
    }

    private String issueToken(String userType, Long userId, String username, Set<String> roles, Set<String> perms) {
        LoginUser lu = new LoginUser();
        lu.setUserType(userType);
        lu.setUserId(userId);
        lu.setUsername(username);
        lu.setNickname(username);
        lu.setRoles(roles);
        lu.setPerms(perms);
        String tk = tokenService.create(lu, false);
        createdTokens.add(tk);
        return tk;
    }

    private void mockAppUser(Long uid) {
        LoginUser lu = new LoginUser();
        lu.setUserType(LoginUser.TYPE_APP);
        lu.setUserId(uid);
        lu.setUsername("13800000001");
        lu.setNickname("测试会员");
        SecurityUtils.set(lu);
    }

    private void mockAdminUser(Long uid, boolean superAdmin) {
        LoginUser lu = new LoginUser();
        lu.setUserType(LoginUser.TYPE_ADMIN);
        lu.setUserId(uid);
        lu.setUsername(superAdmin ? "admin" : "yunying");
        lu.setNickname(superAdmin ? "超级管理员" : "运营人员");
        lu.setRoles(superAdmin ? Set.of("admin") : Set.of("operator"));
        lu.setPerms(superAdmin ? Set.of("*:*:*") : Set.of("system:user:edit", "system:user:resetPwd", "system:user:add"));
        SecurityUtils.set(lu);
    }

    /** P0-1: /api/auth/** 禁止 App 会员跨端越权访问，且缺失管理员不抛 NPE */
    @Test
    void p01_authEndpointsRejectAppTokenAndMissingAdmin() throws Exception {
        String appToken = issueToken(LoginUser.TYPE_APP, 1L, "13800000001", Set.of(), Set.of());
        Method menusMethod = AuthController.class.getMethod("menus");
        HandlerMethod hm = new HandlerMethod(authController, menusMethod);

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/auth/menus");
        req.addHeader(TokenService.HEADER, "Bearer " + appToken);
        MockHttpServletResponse resp = new MockHttpServletResponse();
        assertFalse(authInterceptor.preHandle(req, resp, hm), "App 令牌访问 /api/auth/menus 必须被拦截");
        assertTrue(resp.getContentAsString().contains("401"));

        // 控制器纵深防御：即使绕过拦截器也必须拒绝 TYPE_APP
        mockAppUser(1L);
        assertEquals(401, assertThrows(BizException.class, () -> authController.menus()).getCode());
        assertEquals(401, assertThrows(BizException.class, () -> authController.info()).getCode());
        AuthController.PwdBody pb = new AuthController.PwdBody();
        pb.setOldPassword("Gd123456");
        pb.setNewPassword("Gd654321");
        assertEquals(401, assertThrows(BizException.class, () -> authController.password(pb)).getCode());
        assertEquals(401, assertThrows(BizException.class, () -> authController.profile(new SysUser())).getCode());

        // 不存在的管理员 ID 返回 401 而非 NPE
        mockAdminUser(999999L, false);
        assertEquals(401, assertThrows(BizException.class, () -> authController.password(pb)).getCode());
        assertEquals(401, assertThrows(BizException.class, () -> authController.profile(new SysUser())).getCode());
    }

    /** P0-2: 全部 7 个模拟支付入口统一受 gd.pay.mock 控制，代码层默认 false */
    @Test
    void p02_allMockPayEndpointsLockedWhenDisabled() {
        setConfig("gd.pay.mock", "false");
        assertFalse(paymentGuard.isMockEnabled());
        assertDoesNotThrow(() -> paymentGuard.assertChannelAllowed(BalanceService.CH_BALANCE), "余额支付不受模拟支付开关限制");
        assertThrows(BizException.class, () -> paymentGuard.assertChannelAllowed(BalanceService.CH_MOCK));

        mockAppUser(1L);
        assertThrows(BizException.class, () -> appWalletController.pay("R_ANY"));
        assertThrows(BizException.class, () -> appShopController.pay("S_ANY", BalanceService.CH_MOCK));
        assertThrows(BizException.class, () -> appCoachController.pay("C_ANY", BalanceService.CH_MOCK));
        assertThrows(BizException.class, () -> appMallController.pay("M_ANY", BalanceService.CH_MOCK));
        assertThrows(BizException.class, () -> appBookingController.payFee(1L, BalanceService.CH_MOCK));
        assertThrows(BizException.class, () -> appV25Controller.mockPay("E_ANY"));

        // AppMineController.pay (先查归属订单再校验开关)
        GdCardOrder co = new GdCardOrder();
        co.setOrderNo("TEST_CO_LOCK_" + System.nanoTime());
        co.setMemberId(1L);
        co.setCardTypeId(1L);
        co.setBaseId(1L);
        co.setAmount(new BigDecimal("211.00"));
        co.setPayStatus(0);
        cardOrderService.save(co);
        assertThrows(BizException.class, () -> appMineController.pay(co.getOrderNo()));

        // 配置行不存在时代码层默认返回 false（fail-closed）
        sysConfigMapper.delete(new LambdaUpdateWrapper<SysConfig>().eq(SysConfig::getConfigKey, "gd.pay.mock"));
        configService.evict("gd.pay.mock");
        assertFalse(paymentGuard.isMockEnabled(), "缺少 gd.pay.mock 配置时必须默认关闭");
    }

    /** P0-3: 收费赛事禁止免费报名绕过，已支付/退款中报名禁止直接取消 */
    @Test
    void p03_paidEventCannotFreeSignupOrDirectCancel() {
        mockAppUser(22L);
        // 赛事 #1 为收费赛 (¥38)
        BizException ex1 = assertThrows(BizException.class, () -> appEventController.signup(1L, null));
        assertTrue(ex1.getMessage().contains("收费赛事"));

        // 下单并模拟支付后禁止调用 /cancel 直接取消
        GdPaymentOrder ord = v25BizService.createEventPayOrder(1L, 22L, "合规测试队", "13800000022", null, null);
        v25BizService.mockPayOrder(ord.getOrderNo(), 22L, false);
        BizException ex2 = assertThrows(BizException.class, () -> appEventController.cancelSignup(1L));
        assertTrue(ex2.getMessage().contains("退款"));

        // 申请退款审核中同样禁止直接取消
        v25BizService.requestRefund(ord.getOrderNo(), 22L, "行程变更");
        BizException ex3 = assertThrows(BizException.class, () -> appEventController.cancelSignup(1L));
        assertTrue(ex3.getMessage().contains("审核中"));
    }

    /** P0-4: 短信码连续 5 次错误立即失效；mock=false 时不泄露 demoCode 且禁止模拟微信登录；单 IP 频控 */
    @Test
    void p04_smsBruteForceLockoutAndMockDefaultsClosed() {
        String phone = "13988776655";
        redisKeysToClean.add("sms:code:" + phone);
        redisKeysToClean.add("sms:cd:" + phone);
        redisKeysToClean.add("sms:fail:" + phone);
        redisKeysToClean.add("sms:ip:198.51.100.77");

        AppAuthController.LoginBody send = new AppAuthController.LoginBody();
        send.setPhone(phone);
        R<Map<String, Object>> sent = appAuthController.sendSms(send);
        String realCode = (String) sent.getData().get("demoCode");
        assertNotNull(realCode);
        String wrongCode = "000000".equals(realCode) ? "111111" : "000000";

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("198.51.100.77");
        for (int i = 1; i <= 5; i++) {
            AppAuthController.LoginBody bad = new AppAuthController.LoginBody();
            bad.setPhone(phone);
            bad.setSmsCode(wrongCode);
            BizException ex = assertThrows(BizException.class, () -> appAuthController.smsLogin(bad, req));
            if (i == 5) assertTrue(ex.getMessage().contains("已失效"));
        }
        // 第 6 次即使输入正确验证码也必须失败（已被销毁）
        AppAuthController.LoginBody retryReal = new AppAuthController.LoginBody();
        retryReal.setPhone(phone);
        retryReal.setSmsCode(realCode);
        assertTrue(assertThrows(BizException.class, () -> appAuthController.smsLogin(retryReal, req)).getMessage().contains("过期"));

        // 关闭 mock 后不返回 demoCode 且拒绝模拟微信登录
        setConfig("gd.sms.mock", "false");
        setConfig("gd.wx.login.mock", "false");
        redisCache.delete("sms:cd:" + phone);
        R<Map<String, Object>> prodSent = appAuthController.sendSms(send);
        assertEquals(Boolean.FALSE, prodSent.getData().get("mock"));
        assertNull(prodSent.getData().get("demoCode"));

        AppAuthController.LoginBody wx = new AppAuthController.LoginBody();
        wx.setPhone(phone);
        assertThrows(BizException.class, () -> appAuthController.wxPhoneLogin(wx, req));

        // 单 IP 频控验证（已达到 20 次上限）
        redisCache.set("sms:ip:198.51.100.77", "20", 1, java.util.concurrent.TimeUnit.HOURS);
        redisCache.delete("sms:cd:" + phone);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(req));
        assertTrue(assertThrows(BizException.class, () -> appAuthController.sendSms(send)).getMessage().contains("频繁"));
    }

    /** P0-5: 在线用户不泄露明文 Token；按 sessionId 可强退；非超管禁改超管与提权；改密/停用立即踢下线 */
    @Test
    void p05_onlineTokenMaskedAndAdminPrivilegeAndKick() {
        String rawTk = issueToken(LoginUser.TYPE_ADMIN, 2L, "yunying", Set.of("operator"), Set.of("gd:member:list"));
        mockAdminUser(1L, true);

        List<Map<String, Object>> rows = monitorController.online("yunying").getData();
        assertFalse(rows.isEmpty());
        String expectedSid = tokenService.sessionId(rawTk);
        Map<String, Object> target = rows.stream().filter(m -> expectedSid.equals(m.get("sessionId"))).findFirst().orElseThrow();
        assertFalse(target.containsKey("token"), "在线列表不得返回明文 token 字段");
        assertNotEquals(rawTk, target.get("sessionId"));
        assertTrue(String.valueOf(target.get("tokenMask")).contains("****"));

        // 按 sessionId 强退成功
        monitorController.forceLogout(expectedSid);
        assertNull(redisCache.get(TokenService.KEY_PREFIX + rawTk, LoginUser.class));

        // 非超管越权防护
        mockAdminUser(2L, false);
        SysUser resetAdmin = new SysUser();
        resetAdmin.setId(1L);
        resetAdmin.setPassword("Hack123456");
        assertEquals(403, assertThrows(BizException.class, () -> userController.resetPwd(resetAdmin)).getCode());

        SysUser editAdmin = new SysUser();
        editAdmin.setId(1L);
        editAdmin.setNickname("被篡改");
        assertEquals(403, assertThrows(BizException.class, () -> userController.edit(editAdmin)).getCode());

        SysUser escalate = new SysUser();
        escalate.setId(2L);
        escalate.setRoleIds(List.of(1L));
        assertEquals(403, assertThrows(BizException.class, () -> userController.edit(escalate)).getCode());

        // 超管重置/停用目标管理员时立即踢掉其在线会话
        mockAdminUser(1L, true);
        String tk2 = issueToken(LoginUser.TYPE_ADMIN, 3L, "kefu", Set.of("service"), Set.of());
        SysUser disable = new SysUser();
        disable.setId(3L);
        disable.setStatus(1);
        userController.status(disable);
        assertNull(redisCache.get(TokenService.KEY_PREFIX + tk2, LoginUser.class), "停用管理员后必须立即失效其会话");

        String tk3 = issueToken(LoginUser.TYPE_ADMIN, 3L, "kefu", Set.of("service"), Set.of());
        SysUser rp = new SysUser();
        rp.setId(3L);
        rp.setPassword("NewPwd1234");
        userController.resetPwd(rp);
        assertNull(redisCache.get(TokenService.KEY_PREFIX + tk3, LoginUser.class), "重置密码后必须立即失效其会话");
    }

    /** P0-6: 账本只读禁写、会员编辑剥离资金字段、跨业务退款拦截、防双退与过期券不复活 */
    @Test
    void p06_ledgerReadOnlyMemberFieldsProtectedAndRefundSafe() {
        mockAdminUser(1L, true);

        // 3 个账本控制器禁止 add/edit/remove
        assertEquals(403, assertThrows(BizException.class, () -> paymentOrderController.add(new GdPaymentOrder())).getCode());
        assertEquals(403, assertThrows(BizException.class, () -> paymentOrderController.remove(List.of(1L))).getCode());
        assertEquals(403, assertThrows(BizException.class, () -> promoRewardController.add(new GdPromoReward())).getCode());
        assertEquals(403, assertThrows(BizException.class, () -> promoRewardController.remove(List.of(1L))).getCode());
        assertEquals(403, assertThrows(BizException.class, () -> promoRelationController.add(new GdPromoRelation())).getCode());
        assertEquals(403, assertThrows(BizException.class, () -> promoRelationController.remove(List.of(1L))).getCode());

        // 编辑会员时资金/绑定字段被强制剥离
        GdMember before = memberService.getById(20L);
        GdMember tamper = new GdMember();
        tamper.setId(20L);
        tamper.setNickname(before.getNickname());
        tamper.setBalance(new BigDecimal("999999.00"));
        tamper.setBeans(888888);
        tamper.setCreditScore(999);
        tamper.setInviterId(999L);
        memberController.edit(tamper);
        GdMember after = memberService.getById(20L);
        assertEquals(0, before.getBalance().compareTo(after.getBalance()));
        assertEquals(before.getBeans(), after.getBeans());
        assertEquals(before.getCreditScore(), after.getCreditScore());
        assertEquals(before.getInviterId(), after.getInviterId());

        // 跨业务订单（bizType=5 商城）禁止走 V25 赛事退款入口
        GdPaymentOrder shopOrd = paymentCenter.recordPaid("TEST_SHOP_XREF_" + System.nanoTime(),
                PaymentCenterService.BIZ_SHOP, 88L, "测试商城单", 20L,
                new BigDecimal("59.00"), BigDecimal.ZERO, new BigDecimal("59.00"), null, 1, null, false, false);
        assertThrows(BizException.class, () -> v25BizService.requestRefund(shopOrd.getOrderNo(), 20L, "跨业务越权"));
        assertThrows(BizException.class, () -> v25BizService.auditRefund(shopOrd.getId(), true, "跨业务越权"));

        // 超时订单禁止模拟支付
        GdPaymentOrder expOrd = v25BizService.createEventPayOrder(1L, 23L, "超时队", "13800000023", null, null);
        payOrderMapper.update(null, new LambdaUpdateWrapper<GdPaymentOrder>()
                .eq(GdPaymentOrder::getId, expOrd.getId())
                .set(GdPaymentOrder::getExpireTime, LocalDateTime.now().minusMinutes(1)));
        assertTrue(assertThrows(BizException.class, () -> v25BizService.mockPayOrder(expOrd.getOrderNo(), 23L, false))
                .getMessage().contains("超时"));

        // 退款后不可二次退款，且已过期优惠券不被复活
        couponBizService.issue(8L, 25L, CouponBizService.SOURCE_INVITE);
        GdMemberCoupon cp = memberCouponMapper.selectList(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<GdMemberCoupon>()
                .eq(GdMemberCoupon::getMemberId, 25L).eq(GdMemberCoupon::getStatus, 0)).get(0);
        GdPaymentOrder evOrd = v25BizService.createEventPayOrder(1L, 25L, "退券队", "13800000025", null, List.of(cp.getId()));
        v25BizService.mockPayOrder(evOrd.getOrderNo(), 25L, false);
        // 模拟券在支付后已过期
        memberCouponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>()
                .eq(GdMemberCoupon::getId, cp.getId())
                .set(GdMemberCoupon::getExpireTime, LocalDateTime.now().minusDays(1)));
        v25BizService.auditRefund(evOrd.getId(), true, "同意退款");
        assertEquals(1, memberCouponMapper.selectById(cp.getId()).getStatus(), "已过期优惠券退款后不得复活为可用");
        assertThrows(BizException.class, () -> v25BizService.auditRefund(evOrd.getId(), true, "重复退款"));
    }
}
