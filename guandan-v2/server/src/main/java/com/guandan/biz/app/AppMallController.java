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

/** 商家商城：浏览、下单、支付、退款 */
@RestController
@RequestMapping("/api/app/mall")
@RequiredArgsConstructor
public class AppMallController {
    private final MerchantService merchantService;
    private final GdGoodsOrderService orderService;
    private final GdMerchantService gdMerchantService;
    private final com.guandan.biz.service.NameHelper nameHelper;

    @Data public static class OrderBody { private Long goodsId; private Integer quantity; private String reason; private List<Long> couponIds; private String remark; }

    @Anonymous
    @GetMapping
    public R<List<Map<String, Object>>> mall(@RequestParam(required = false) Long baseId) { return R.ok(merchantService.mall(baseId)); }

    @Anonymous
    @GetMapping("/goods/{id}")
    public R<Map<String, Object>> goods(@PathVariable Long id) { return R.ok(merchantService.goodsDetail(id)); }

    @PostMapping("/orders")
    public R<GdGoodsOrder> create(@RequestBody OrderBody b) { return R.ok(merchantService.createOrder(SecurityUtils.userId(), b.getGoodsId(), b.getQuantity(), b.getCouponIds(), b.getRemark())); }

    /** channel：1 模拟支付 / 4 余额 */
    @PostMapping("/orders/{orderNo}/pay")
    public R<GdGoodsOrder> pay(@PathVariable String orderNo, @RequestParam(defaultValue = "1") int channel) {
        if (channel != BalanceService.CH_MOCK && channel != BalanceService.CH_BALANCE) throw new BizException("支付方式有误");
        return R.ok("支付成功", merchantService.pay(orderNo, SecurityUtils.userId(), channel));
    }

    @GetMapping("/orders")
    public R<PageResult<GdGoodsOrder>> orders(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize) {
        Page<GdGoodsOrder> p = orderService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getMemberId, SecurityUtils.userId())
                .in(GdGoodsOrder::getPayStatus, 1, 3).orderByDesc(GdGoodsOrder::getId));
        Map<Long, String> names = new HashMap<>();
        nameHelper.bases(p.getRecords(), GdGoodsOrder::getBaseId, GdGoodsOrder::setBaseName);
        for (GdGoodsOrder o : p.getRecords()) o.setMerchantName(names.computeIfAbsent(o.getMerchantId(), k -> { GdMerchant m = gdMerchantService.getById(k); return m == null ? "-" : m.getName(); }));
        return R.ok(PageResult.of(p));
    }

    @PostMapping("/orders/{id}/refund")
    public R<Void> refund(@PathVariable Long id, @RequestBody(required = false) OrderBody b) {
        merchantService.refund(id, SecurityUtils.userId(), b == null || b.getReason() == null ? "会员申请退款" : b.getReason());
        return R.okMsg("已退款");
    }
}
