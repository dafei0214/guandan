package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 掼蛋供应商城（平台自营）：浏览、购物车、地址、下单支付、物流、收货 */
@RestController
@RequestMapping("/api/app/shop")
@RequiredArgsConstructor
public class AppShopController {
    private final ShopService shopService;
    private final com.guandan.biz.mapper.GdShopCartMapper cartMapper;
    private final GdShopCategoryService categoryService;
    private final GdShopGoodsService goodsService;
    private final GdShopOrderService orderService;
    private final com.guandan.system.service.ConfigService configService;
    private final PaymentGuard paymentGuard;
    private final GdMemberService memberService;

    @Data public static class CartBody { private Long skuId; private Integer quantity; private Integer checked; private List<Long> ids; }
    @Data public static class OrderBody { private List<Long> cartIds; private List<ShopService.Line> items; private Long addressId; private String remark; private String reason; }

    /** 轻量运费配置接口，避免购物车等页面拉取整页 /shop/home */
    @Anonymous
    @GetMapping("/config")
    public R<Map<String, Object>> config() {
        return R.ok(Map.of(
                "freeFreight", new java.math.BigDecimal(configService.get("gd.shop.freeFreight", "199")),
                "freight", new java.math.BigDecimal(configService.get("gd.shop.freight", "10")),
                "payMinutes", configService.getLong("gd.shop.payMinutes", 30L)
        ));
    }

    @Anonymous
    @GetMapping("/home")
    public R<Map<String, Object>> home() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("categories", categoryService.list(new LambdaQueryWrapper<GdShopCategory>().eq(GdShopCategory::getStatus, 0).orderByAsc(GdShopCategory::getSort)));
        List<GdShopGoods> rec = goodsService.list(new LambdaQueryWrapper<GdShopGoods>().eq(GdShopGoods::getStatus, ShopService.G_ON).eq(GdShopGoods::getRecommend, 1).orderByAsc(GdShopGoods::getSort).last("limit 6"));
        List<GdShopGoods> ip = goodsService.list(new LambdaQueryWrapper<GdShopGoods>().eq(GdShopGoods::getStatus, ShopService.G_ON).eq(GdShopGoods::getTag, 1).orderByAsc(GdShopGoods::getSort).last("limit 8"));
        shopService.fillGoods(rec, false); shopService.fillGoods(ip, false);
        r.put("recommend", rec); r.put("ip", ip);
        r.put("freight", configService.get("gd.shop.freight", "10")); r.put("freeFreight", configService.get("gd.shop.freeFreight", "199"));
        r.put("beanRate", configService.getLong("gd.shop.beanRate", 10L));
        com.guandan.framework.auth.LoginUser lu = SecurityUtils.get();
        int myBeans = 0;
        if (lu != null && com.guandan.framework.auth.LoginUser.TYPE_APP.equals(lu.getUserType())) {
            GdMember gm = memberService.getById(lu.getUserId());
            if (gm != null && gm.getBeans() != null) myBeans = gm.getBeans();
        }
        r.put("memberBeans", myBeans);
        return R.ok(r);
    }

    @Anonymous
    @GetMapping("/goods")
    public R<PageResult<GdShopGoods>> goods(@RequestParam(required = false) Long categoryId, @RequestParam(required = false) Integer tag, @RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "default") String sort, @RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize) {
        LambdaQueryWrapper<GdShopGoods> q = new LambdaQueryWrapper<GdShopGoods>().eq(GdShopGoods::getStatus, ShopService.G_ON)
                .eq(categoryId != null, GdShopGoods::getCategoryId, categoryId).eq(tag != null, GdShopGoods::getTag, tag)
                .and(keyword != null && !keyword.isBlank(), w -> w.like(GdShopGoods::getName, keyword).or().like(GdShopGoods::getSubtitle, keyword));
        switch (sort) {
            case "sales" -> q.orderByDesc(GdShopGoods::getSoldCount);
            case "priceAsc" -> q.orderByAsc(GdShopGoods::getPrice);
            case "priceDesc" -> q.orderByDesc(GdShopGoods::getPrice);
            default -> q.orderByDesc(GdShopGoods::getRecommend).orderByAsc(GdShopGoods::getSort);
        }
        Page<GdShopGoods> p = goodsService.page(new Page<>(Math.max(1, pageNum), Math.min(Math.max(1, pageSize), 50)), q.orderByDesc(GdShopGoods::getId));
        shopService.fillGoods(p.getRecords(), false);
        return R.ok(PageResult.of(p));
    }

    @Anonymous
    @GetMapping("/goods/{id}")
    public R<GdShopGoods> goodsDetail(@PathVariable Long id) {
        GdShopGoods g = shopService.onSaleGoods(id);
        shopService.fillGoods(new ArrayList<>(List.of(g)), true);
        return R.ok(g);
    }

    // ---------- 购物车 ----------
    @GetMapping("/cart")
    public R<List<GdShopCart>> cart() { return R.ok(shopService.cart(SecurityUtils.userId())); }

    @GetMapping("/cart/count")
    public R<Integer> cartCount() {
        List<GdShopCart> rows = cartMapper.selectList(new LambdaQueryWrapper<GdShopCart>()
                .select(GdShopCart::getQuantity)
                .eq(GdShopCart::getMemberId, SecurityUtils.userId()));
        return R.ok(rows.stream().mapToInt(c -> c.getQuantity() == null ? 0 : c.getQuantity()).sum());
    }

    @PostMapping("/cart")
    public R<Void> addCart(@RequestBody CartBody b) { shopService.addCart(SecurityUtils.userId(), b.getSkuId(), b.getQuantity() == null ? 1 : b.getQuantity()); return R.okMsg("已加入购物车"); }

    @PutMapping("/cart/check-all")
    public R<Void> checkAllCart(@RequestBody CartBody b) {
        shopService.checkAllCart(SecurityUtils.userId(), b.getIds(), b.getChecked() == null ? 1 : b.getChecked());
        return R.ok();
    }

    @PutMapping("/cart/{id}")
    public R<Void> updateCart(@PathVariable Long id, @RequestBody CartBody b) { shopService.updateCart(SecurityUtils.userId(), id, b.getQuantity(), b.getChecked()); return R.ok(); }

    @DeleteMapping("/cart")
    public R<Void> removeCart(@RequestParam List<Long> ids) { shopService.removeCart(SecurityUtils.userId(), ids); return R.okMsg("已删除"); }

    // ---------- 地址 ----------
    @GetMapping("/addresses")
    public R<List<GdShopAddress>> addresses() { return R.ok(shopService.addresses(SecurityUtils.userId())); }

    @PostMapping("/addresses")
    public R<GdShopAddress> saveAddress(@RequestBody GdShopAddress a) { return R.ok("已保存", shopService.saveAddress(SecurityUtils.userId(), a)); }

    @DeleteMapping("/addresses/{id}")
    public R<Void> removeAddress(@PathVariable Long id) { shopService.removeAddress(SecurityUtils.userId(), id); return R.okMsg("已删除"); }

    // ---------- 订单 ----------
    @PostMapping("/orders/preview")
    public R<Map<String, Object>> preview(@RequestBody OrderBody b) { return R.ok(shopService.preview(SecurityUtils.userId(), b.getCartIds(), b.getItems())); }

    @PostMapping("/orders")
    public R<GdShopOrder> create(@RequestBody OrderBody b) { return R.ok("下单成功，请完成支付", shopService.create(SecurityUtils.userId(), b.getCartIds(), b.getItems(), b.getAddressId(), b.getRemark())); }

    /** channel：1 模拟支付 / 4 余额 */
    @PostMapping("/orders/{orderNo}/pay")
    public R<GdShopOrder> pay(@PathVariable String orderNo, @RequestParam(defaultValue = "1") int channel) {
        paymentGuard.assertChannelAllowed(channel);
        return R.ok("支付成功", shopService.pay(orderNo, SecurityUtils.userId(), channel));
    }

    @GetMapping("/orders")
    public R<PageResult<GdShopOrder>> orders(@RequestParam(required = false) Integer status, @RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize) {
        Page<GdShopOrder> p = orderService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdShopOrder>().eq(GdShopOrder::getMemberId, SecurityUtils.userId())
                .eq(status != null, GdShopOrder::getStatus, status).orderByDesc(GdShopOrder::getId));
        for (GdShopOrder o : p.getRecords()) o.setItems(shopService.items(o.getId()));
        return R.ok(PageResult.of(p));
    }

    @GetMapping("/orders/{id}")
    public R<GdShopOrder> order(@PathVariable Long id) { return R.ok(shopService.detail(id, SecurityUtils.userId())); }

    @PostMapping("/orders/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id, @RequestBody(required = false) OrderBody b) {
        shopService.cancel(id, SecurityUtils.userId(), b == null ? null : b.getReason());
        return R.okMsg("订单已取消");
    }

    @PostMapping("/orders/{id}/receive")
    public R<Void> receive(@PathVariable Long id) { shopService.receive(id, SecurityUtils.userId()); return R.okMsg("已确认收货"); }
}
