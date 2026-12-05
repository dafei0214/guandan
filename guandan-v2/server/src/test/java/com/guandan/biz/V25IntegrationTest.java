package com.guandan.biz;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * v2.5 全量增量业务集成验收测试（全部 @Transactional 自动回滚，不污染演示库）
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "guandan.storage.type=local",
        "guandan.db.auto-init=false"
})
class V25IntegrationTest {

    @Autowired private V25BizService v25;
    @Autowired private EventArrangeService arrangeService;
    @Autowired private CouponBizService couponBizService;
    @Autowired private GdMemberCouponService memberCouponService;
    @Autowired private GdEventService eventService;
    @Autowired private GdEventSignupService signupService;
    @Autowired private GdEventTableService tableService;
    @Autowired private GdOrgService orgService;
    @Autowired private GdAwardService awardService;
    @Autowired private GdMerchantGoodsService merchantGoodsService;
    @Autowired private GdGoodsOrderService goodsOrderService;
    @Autowired private MerchantService merchantService;
    @Autowired private LikeService likeService;

    @Autowired private PaymentOrderController paymentOrderController;
    @Autowired private OrgController orgController;
    @Autowired private OrgMemberController orgMemberController;
    @Autowired private MerchantGoodsController merchantGoodsController;
    @Autowired private GoodsOrderController goodsOrderController;
    @Autowired private AwardController awardController;
    @Autowired private InstructorController instructorController;

    private void mockAdmin(Long userId, String username, Long baseId, Set<String> roles, Set<String> perms) {
        LoginUser lu = new LoginUser();
        lu.setUserType(LoginUser.TYPE_ADMIN);
        lu.setUserId(userId);
        lu.setUsername(username);
        lu.setNickname(username);
        lu.setBaseId(baseId);
        lu.setRoles(roles);
        lu.setPerms(perms);
        SecurityUtils.set(lu);
    }

    @AfterEach
    void cleanupAuth() {
        SecurityUtils.clear();
    }

    @Test
    void testGrowthArchiveAndAwards() {
        Map<String, Object> archive = v25.growthArchive(1L);
        assertNotNull(archive.get("member"));
        assertFalse(((List<?>) archive.get("curve")).isEmpty());
        assertFalse(((List<?>) archive.get("timeline")).isEmpty());
        assertFalse(((List<?>) archive.get("awards")).isEmpty());
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) archive.get("summary");
        assertTrue(((Number) summary.get("awardCount")).intValue() >= 1);
    }

    @Test
    void testLikeUnlockAndCouponStackingAndIdempotentPayAndRefund() {
        // 1. 集赞任务（助力码 LIKE2026A1，已并入统一集赞）预置 2/3，第 3 位牌友输入助力码点赞后自动解锁发 LIKE_GROUP(¥20) 券
        GdLikeTask task = likeService.byCode("like2026a1");
        GdLikeTask after = likeService.like(task.getId(), 4L);
        assertEquals(LikeService.L_UNLOCKED, after.getStatus());
        assertThrows(BizException.class, () -> likeService.like(task.getId(), 5L));

        // 找到刚发放的 LIKE_GROUP 券（templateId=7）
        GdMemberCoupon likeCoupon = memberCouponService.list(new LambdaQueryWrapper<GdMemberCoupon>()
                .eq(GdMemberCoupon::getMemberId, 1L).eq(GdMemberCoupon::getTemplateId, 7L)
                .eq(GdMemberCoupon::getStatus, 0).orderByDesc(GdMemberCoupon::getId)).get(0);

        // 再发两张同组 INVITE_GROUP(¥10, templateId=8) 给 memberId=20 测试互斥与跨组叠加
        Long uid = 20L;
        couponBizService.issue(7L, uid, CouponBizService.SOURCE_ACTIVITY);
        couponBizService.issue(8L, uid, CouponBizService.SOURCE_INVITE);
        couponBizService.issue(8L, uid, CouponBizService.SOURCE_INVITE);
        List<GdMemberCoupon> inviteCoupons = memberCouponService.list(new LambdaQueryWrapper<GdMemberCoupon>()
                .eq(GdMemberCoupon::getMemberId, uid).eq(GdMemberCoupon::getTemplateId, 8L).eq(GdMemberCoupon::getStatus, 0));
        GdMemberCoupon likeC20 = memberCouponService.list(new LambdaQueryWrapper<GdMemberCoupon>()
                .eq(GdMemberCoupon::getMemberId, uid).eq(GdMemberCoupon::getTemplateId, 7L).eq(GdMemberCoupon::getStatus, 0)).get(0);
        assertTrue(inviteCoupons.size() >= 2);
        assertNotNull(likeCoupon);

        // 2. 同组互斥校验必须拦截
        assertThrows(BizException.class, () ->
                v25.calcCouponDiscount(uid, List.of(inviteCoupons.get(0).getId(), inviteCoupons.get(1).getId()), new BigDecimal("38.00")));

        // 3. 跨组叠加校验：¥20 (LIKE_GROUP) + ¥10 (INVITE_GROUP) = ¥30
        List<Long> crossPair = List.of(likeC20.getId(), inviteCoupons.get(0).getId());
        assertEquals(0, new BigDecimal("30.00").compareTo(v25.calcCouponDiscount(uid, crossPair, new BigDecimal("38.00"))));

        // 4. 收费赛事 #1 (¥38) 下单 -> 实付 ¥8 -> 幂等模拟支付 -> 赛前申请退款 -> 管理员同意退款（券退回、名额释放）
        int beforeCount = eventService.getById(1L).getSignupCount();
        GdPaymentOrder ord = v25.createEventPayOrder(1L, uid, "测试战队", "13800000020", null, crossPair);
        assertEquals(0, new BigDecimal("8.00").compareTo(ord.getPayAmount()));
        assertEquals(0, ord.getPayStatus());
        assertEquals(beforeCount + 1, eventService.getById(1L).getSignupCount());

        GdPaymentOrder paid1 = v25.mockPayOrder(ord.getOrderNo(), uid, false);
        assertEquals(1, paid1.getPayStatus());
        assertEquals("SIM_WX_" + ord.getOrderNo(), paid1.getTransactionId());
        // 幂等重复支付返回同一订单不报错
        GdPaymentOrder paid2 = v25.mockPayOrder(ord.getOrderNo(), uid, false);
        assertEquals(paid1.getTransactionId(), paid2.getTransactionId());
        // 券已核销
        assertEquals(1, memberCouponService.getById(likeC20.getId()).getStatus());

        // 赛前退款 + 审核通过
        v25.requestRefund(ord.getOrderNo(), uid, "集成测试退款");
        v25.auditRefund(ord.getId(), true, "测试同意");
        assertEquals(0, memberCouponService.getById(likeC20.getId()).getStatus());
        assertEquals(beforeCount, eventService.getById(1L).getSignupCount());
    }

    @Test
    void testMerchantOrderScopeIsolationAndVerify() {
        // v2.5 的基地引流套餐已并入统一商家体系：基地自营商家 + 商家商品 + 商品订单
        GdMerchantGoods g = merchantGoodsService.getOne(new LambdaQueryWrapper<GdMerchantGoods>().eq(GdMerchantGoods::getName, "雨花茶双人竞技畅饮套餐"));
        assertNotNull(g);
        int stockBefore = g.getStock();
        GdGoodsOrder created = merchantService.createOrder(1L, g.getId(), 1, null, "测试套餐");
        assertEquals(1L, created.getBaseId());
        GdGoodsOrder mo = merchantService.pay(created.getOrderNo(), 1L, BalanceService.CH_MOCK);
        assertEquals(1, mo.getPayStatus());
        assertEquals(stockBefore - 1, merchantGoodsService.getById(g.getId()).getStock());

        // 跨基地核销必须返回 403
        BizException ex = assertThrows(BizException.class, () -> merchantService.verify(mo.getVerifyCode(), null, 2L, "otherowner"));
        assertEquals(403, ex.getCode());

        // 本基地核销成功
        GdGoodsOrder verified = merchantService.verify(mo.getVerifyCode(), null, 1L, "baseowner");
        assertEquals(MerchantService.V_USED, verified.getVerifyStatus());

        // 重复核销被拒绝
        assertThrows(BizException.class, () -> merchantService.verify(mo.getVerifyCode(), null, 1L, "baseowner"));

        // 商品订单可叠加立减券：INVITE_GROUP(¥10) 抵扣后实付 = 原价 - 10
        couponBizService.issue(8L, 21L, CouponBizService.SOURCE_INVITE);
        GdMemberCoupon c = memberCouponService.list(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getMemberId, 21L).eq(GdMemberCoupon::getTemplateId, 8L).eq(GdMemberCoupon::getStatus, 0)).get(0);
        GdGoodsOrder o2 = merchantService.createOrder(21L, g.getId(), 1, List.of(c.getId()), null);
        assertEquals(0, g.getPrice().subtract(new BigDecimal("10")).compareTo(o2.getPayAmount()));
        merchantService.pay(o2.getOrderNo(), 21L, BalanceService.CH_MOCK);
        assertEquals(1, memberCouponService.getById(c.getId()).getStatus());
        merchantService.refund(o2.getId(), 21L, "测试退款");
        assertEquals(0, memberCouponService.getById(c.getId()).getStatus());
    }

    @Test
    void testOrgAuditAndJoinToggle() {
        // 审核待审核组织 #4
        v25.auditOrg(4L, 1, "集成测试通过");
        assertEquals(1, orgService.getById(4L).getAuditStatus());

        // 普通会员加入与退出
        assertTrue(v25.toggleJoinOrg(1L, 15L));
        assertFalse(v25.toggleJoinOrg(1L, 15L));

        // 负责人不可直接退出
        assertThrows(BizException.class, () -> v25.toggleJoinOrg(1L, 1L));
    }

    @Test
    void testMultiFormatArrangeAndHmacAndSwap() {
        // 1. HMAC 签名校验（有效通过、篡改 403）
        List<GdEventTable> ev5Tables = arrangeService.tables(5L, 1);
        assertFalse(ev5Tables.isEmpty());
        GdEventTable t0 = ev5Tables.get(0);
        String validSig = arrangeService.signTable(5L, t0.getRoundNo(), t0.getId());
        assertDoesNotThrow(() -> arrangeService.verifyTableSig(t0, validSig));
        BizException bad = assertThrows(BizException.class, () -> arrangeService.verifyTableSig(t0, "deadbeef"));
        assertEquals(403, bad.getCode());

        // 2. 手动换桌
        if (ev5Tables.size() >= 2) {
            GdEventTable t1 = ev5Tables.get(1);
            int no0 = t0.getTableNo(), no1 = t1.getTableNo();
            arrangeService.swapTables(t0.getId(), t1.getId(), "tableNo", "admin");
            assertEquals(no1, tableService.getById(t0.getId()).getTableNo());
            assertEquals(no0, tableService.getById(t1.getId()).getTableNo());
        }

        // 3. 贝格尔单循环赛制 (format=3) 对新建测试赛事编排 6 人 -> 3 桌
        GdEvent rr = new GdEvent();
        rr.setName("贝格尔测试赛"); rr.setBaseId(1L); rr.setEventType(1); rr.setPlayMode(1);
        rr.setFormat(3); rr.setTotalRounds(5); rr.setMaxPlayers(16); rr.setSignupCount(6); rr.setStatus(0);
        eventService.save(rr);
        for (long mid = 1; mid <= 6; mid++) {
            GdEventSignup s = new GdEventSignup();
            s.setEventId(rr.getId()); s.setMemberId(mid); s.setStatus(0); s.setPayStatus(1);
            signupService.save(s);
        }
        int r1 = arrangeService.arrangeNext(rr.getId());
        assertEquals(1, r1);
        assertFalse(arrangeService.tables(rr.getId(), 1).isEmpty());

        // 4. 单败淘汰赛 (format=5) 5 队含轮空编排
        GdEvent ko = new GdEvent();
        ko.setName("单败淘汰测试赛"); ko.setBaseId(1L); ko.setEventType(1); ko.setPlayMode(1);
        ko.setFormat(5); ko.setTotalRounds(3); ko.setMaxPlayers(16); ko.setSignupCount(5); ko.setStatus(0);
        eventService.save(ko);
        for (long mid = 1; mid <= 5; mid++) {
            GdEventSignup s = new GdEventSignup();
            s.setEventId(ko.getId()); s.setMemberId(mid); s.setStatus(0); s.setPayStatus(1);
            signupService.save(s);
        }
        int kr1 = arrangeService.arrangeNext(ko.getId());
        assertEquals(1, kr1);
        List<GdEventTable> koTables = arrangeService.tables(ko.getId(), 1);
        assertFalse(koTables.isEmpty());
        assertTrue(koTables.stream().anyMatch(x -> x.getStatus() == EventArrangeService.T_BYE), "奇数参赛应自动产生轮空");
    }

    @Test
    void testAdminControllersAndBaseOwnerScope() {
        mockAdmin(1L, "admin", null, Set.of("admin"), Set.of("*:*:*"));
        Map<String, String> q = new HashMap<>();
        assertEquals(200, paymentOrderController.page(q).getCode());
        assertEquals(200, orgController.page(q).getCode());
        assertEquals(200, orgMemberController.page(q).getCode());
        assertEquals(200, merchantGoodsController.page(q).getCode());
        assertEquals(200, goodsOrderController.page(q).getCode());
        assertEquals(200, awardController.page(q).getCode());
        assertEquals(200, instructorController.page(q).getCode());

        // 赛事 #4 自动补发前八强证书，第二次调用应幂等返回 0（不重复发证）
        R<Integer> aw1 = awardController.autoAward(4L);
        assertEquals(200, aw1.getCode());
        assertTrue(aw1.getData() >= 0);
        R<Integer> aw2 = awardController.autoAward(4L);
        assertEquals(200, aw2.getCode());
        assertEquals(0, aw2.getData());

        // 基地馆长 (baseId=1) 查询商品订单只能看到在本基地核销的订单，访问基地3的订单应 403
        mockAdmin(4L, "baseowner", 1L, Set.of("baseowner"), Set.of("gd:goodsOrder:list", "gd:goodsOrder:query"));
        var scoped = goodsOrderController.page(q).getData().getRecords();
        assertFalse(scoped.isEmpty());
        assertTrue(scoped.stream().allMatch(x -> Long.valueOf(1L).equals(x.getBaseId())));
        GdGoodsOrder other = goodsOrderService.getOne(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getBaseId, 3L).last("limit 1"));
        BizException crossBase = assertThrows(BizException.class, () -> goodsOrderController.get(other.getId()));
        assertEquals(403, crossBase.getCode());
    }
}
