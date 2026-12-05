package com.guandan.biz;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/** v2.7 陪打 / 供应商城 / 注册隐私 集成测试（@Transactional 自动回滚） */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {"guandan.storage.type=local", "guandan.db.auto-init=false"})
class V27IntegrationTest {
    @Autowired private CoachService coachService;
    @Autowired private GdCoachBookingService bookingService;
    @Autowired private GdCoachService gdCoachService;
    @Autowired private GdPaymentOrderService payOrderService;
    @Autowired private BalanceService balanceService;
    @Autowired private PrivacyService privacyService;
    @Autowired private GdMemberService memberService;
    @Autowired private ShopService shopService;
    @Autowired private GdShopSkuService skuService;
    @Autowired private GdShopOrderService shopOrderService;
    @Autowired private GdShopAddressService addressService;

    /** 找到陪打师 7（江南牌王）可约的下一个日期 */
    private LocalDate nextDay(GdCoach c, int plus) {
        LocalDate d = LocalDate.now().plusDays(plus);
        while (!("," + c.getWeekdays() + ",").contains("," + d.getDayOfWeek().getValue() + ",")) d = d.plusDays(1);
        return d;
    }

    @Test
    void coachBookingFlow() {
        GdCoach c = gdCoachService.getById(7L);
        LocalDate d = nextDay(c, 3);
        // 起订小时、可约时段、冲突校验
        assertThrows(BizException.class, () -> coachService.book(1L, 7L, d, "14:00", 1, null, null, null, null));
        assertThrows(BizException.class, () -> coachService.book(1L, 7L, d, "21:00", 2, null, null, null, null));
        assertThrows(BizException.class, () -> coachService.book(2L, 7L, d, "14:00", 2, null, null, null, null), "不能约自己");
        GdCoachBooking b = coachService.book(1L, 7L, d, "14:00", 2, null, "新街口", null, null);
        assertEquals(0, new BigDecimal("196.00").compareTo(b.getAmount()));
        assertThrows(BizException.class, () -> coachService.book(4L, 7L, d, "15:00", 2, null, null, null, null), "时段冲突");
        // 余额支付 → 待确认 → 陪打师拒绝 → 退回余额、支付流水置为已退款
        BigDecimal before = balanceService.balance(1L);
        coachService.pay(b.getBookingNo(), 1L, BalanceService.CH_BALANCE);
        assertEquals(0, before.subtract(new BigDecimal("196.00")).compareTo(balanceService.balance(1L)));
        assertEquals(CoachService.B_WAIT, bookingService.getById(b.getId()).getStatus());
        coachService.reject(b.getId(), 2L, "时间冲突");
        assertEquals(CoachService.B_REJECTED, bookingService.getById(b.getId()).getStatus());
        assertEquals(0, before.compareTo(balanceService.balance(1L)));
        assertEquals(3, payOrderService.getOne(new LambdaQueryWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, "P" + b.getBookingNo())).getPayStatus());
        // 拒绝后时段释放，可再次预约
        GdCoachBooking b2 = coachService.book(4L, 7L, d, "15:00", 2, null, null, null, null);
        coachService.pay(b2.getBookingNo(), 4L, BalanceService.CH_MOCK);
        coachService.confirm(b2.getId(), 2L);
        assertThrows(BizException.class, () -> coachService.finish(b2.getId(), 2L, true), "开始前不能完成");
        coachService.cancelByMember(b2.getId(), 4L, "改期");
        assertEquals(CoachService.B_CANCELED, bookingService.getById(b2.getId()).getStatus());
    }

    @Test
    void coachFinishAndReview() {
        // 演示数据：预约 7（会员 8，昨天，已确认）
        GdCoachBooking b = bookingService.getOne(new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getBookingNo, "C202612031900000007"));
        int orders = gdCoachService.getById(7L).getOrderCount();
        coachService.finish(b.getId(), 2L, true);
        assertEquals(orders + 1, gdCoachService.getById(7L).getOrderCount());
        assertThrows(BizException.class, () -> coachService.review(b.getId(), 1L, 5, "不是本人"));
        coachService.review(b.getId(), 8L, 5, "很好");
        assertThrows(BizException.class, () -> coachService.review(b.getId(), 8L, 5, "重复"));
        assertEquals(6, gdCoachService.getById(7L).getRatingCount());
    }

    @Test
    void coachApplyAndAudit() {
        GdCoach in = new GdCoach();
        in.setName("测试陪打"); in.setAreas("新街口"); in.setApplyLevel(2); in.setWeekdays("6,7"); in.setTimeStart("10:00"); in.setTimeEnd("18:00");
        GdCoach c = coachService.apply(20L, in);
        assertEquals(CoachService.C_PENDING, c.getStatus());
        coachService.audit(c.getId(), true, 1, null);
        GdCoach after = gdCoachService.getById(c.getId());
        assertEquals(CoachService.C_ACTIVE, after.getStatus());
        assertEquals(1, after.getLevel());
        coachService.setOpen(20L, false);
        assertEquals(CoachService.C_PAUSED, gdCoachService.getById(c.getId()).getStatus());
    }

    @Test
    void privacy() {
        GdMember m = memberService.getById(13L);
        assertFalse(privacyService.visible(13L, PrivacyService.PHONE, 1L), "默认隐藏手机号");
        assertTrue(privacyService.visible(13L, PrivacyService.PHONE, 13L), "本人可见");
        privacyService.mask(m, 1L);
        assertTrue(m.getPhone().contains("****"));
        assertNotNull(m.getRankLevel());
    }

    private GdShopSku sku(long goodsId, String spec) {
        return skuService.getOne(new LambdaQueryWrapper<GdShopSku>().eq(GdShopSku::getGoodsId, goodsId).eq(GdShopSku::getSpecName, spec));
    }

    @Test
    void shopCartOrderPayRefund() {
        GdShopSku poker = sku(3, "单副"), cloth = sku(1, "100×100cm 墨绿");
        Long addr = addressService.getOne(new LambdaQueryWrapper<GdShopAddress>().eq(GdShopAddress::getMemberId, 1L).eq(GdShopAddress::getIsDefault, 1)).getId();
        shopService.addCart(1L, poker.getId(), 2);
        shopService.addCart(1L, poker.getId(), 1);
        java.util.List<GdShopCart> cart = shopService.cart(1L);
        assertEquals(3, cart.stream().filter(c -> c.getSkuId().equals(poker.getId())).findFirst().orElseThrow().getQuantity());
        assertThrows(BizException.class, () -> shopService.addCart(1L, poker.getId(), 999999));
        // 未满 199 收运费
        java.util.Map<String, Object> pv = shopService.preview(1L, cart.stream().map(GdShopCart::getId).toList(), null);
        assertEquals(0, new BigDecimal("10").compareTo((BigDecimal) pv.get("freight")));
        GdShopOrder o = shopService.create(1L, cart.stream().map(GdShopCart::getId).toList(), null, addr, "测试");
        assertEquals(0, new BigDecimal("30.70").compareTo(o.getPayAmount()));
        assertTrue(shopService.cart(1L).isEmpty(), "下单后清空已结算的购物车");
        assertEquals(poker.getStock() - 3, skuService.getById(poker.getId()).getStock(), "下单锁库存");
        BigDecimal before = balanceService.balance(1L);
        shopService.pay(o.getOrderNo(), 1L, BalanceService.CH_BALANCE);
        assertEquals(0, before.subtract(o.getPayAmount()).compareTo(balanceService.balance(1L)));
        // 待发货取消 → 退款并恢复库存
        shopService.cancel(o.getId(), 1L, "不想要了");
        assertEquals(ShopService.S_REFUNDED, shopOrderService.getById(o.getId()).getStatus());
        assertEquals(0, before.compareTo(balanceService.balance(1L)));
        assertEquals(poker.getStock(), skuService.getById(poker.getId()).getStock());
        // 满 199 包邮 → 发货 → 收货
        ShopService.Line l = new ShopService.Line(); l.setSkuId(cloth.getId()); l.setQuantity(3);
        GdShopOrder o2 = shopService.create(1L, null, java.util.List.of(l), addr, null);
        assertEquals(0, BigDecimal.ZERO.compareTo(o2.getFreight()));
        shopService.pay(o2.getOrderNo(), 1L, BalanceService.CH_MOCK);
        assertThrows(BizException.class, () -> shopService.receive(o2.getId(), 1L), "未发货不能收货");
        shopService.ship(o2.getId(), "顺丰速运", "SF0001", "admin");
        assertThrows(BizException.class, () -> shopService.cancel(o2.getId(), 1L, null), "已发货不能自行取消");
        shopService.receive(o2.getId(), 1L);
        GdShopOrder d = shopService.detail(o2.getId(), 1L);
        assertEquals(ShopService.S_DONE, d.getStatus());
        assertTrue(d.getLogistics().size() >= 3);
        // 售后：后台退款
        shopService.adminRefund(o2.getId(), "质量问题");
        assertEquals(ShopService.S_REFUNDED, shopOrderService.getById(o2.getId()).getStatus());
    }

    @Test
    void shopUnpaidCancelReleasesStock() {
        GdShopSku s = sku(9, "大号 30cm");
        Long addr = addressService.list(new LambdaQueryWrapper<GdShopAddress>().eq(GdShopAddress::getMemberId, 1L)).get(0).getId();
        ShopService.Line l = new ShopService.Line(); l.setSkuId(s.getId()); l.setQuantity(2);
        GdShopOrder o = shopService.create(1L, null, java.util.List.of(l), addr, null);
        assertEquals(s.getStock() - 2, skuService.getById(s.getId()).getStock());
        shopService.cancel(o.getId(), 1L, null);
        assertEquals(ShopService.S_CANCELED, shopOrderService.getById(o.getId()).getStatus());
        assertEquals(s.getStock(), skuService.getById(s.getId()).getStock());
        assertThrows(BizException.class, () -> shopService.create(2L, null, java.util.List.of(l), addr, null), "不能用别人的地址");
    }
}
