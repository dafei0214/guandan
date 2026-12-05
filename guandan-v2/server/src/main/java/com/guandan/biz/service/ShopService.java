package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** 掼蛋供应商城（平台自营）：商品规格、购物车、收货地址、下单、模拟支付、发货物流、确认收货、取消退款 */
@Service
@RequiredArgsConstructor
public class ShopService {
    /** 订单状态：0 待支付 1 待发货 2 已发货 3 已完成 4 已取消 5 已退款 */
    public static final int S_UNPAID = 0, S_WAIT_SHIP = 1, S_SHIPPED = 2, S_DONE = 3, S_CANCELED = 4, S_REFUNDED = 5;
    public static final int G_ON = 0, G_OFF = 1;
    public static final int PAY_BIZ_SHOP = 5;
    private static final DateTimeFormatter NO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final GdShopGoodsMapper goodsMapper;
    private final GdShopSkuMapper skuMapper;
    private final GdShopCartMapper cartMapper;
    private final GdShopAddressMapper addressMapper;
    private final GdShopOrderMapper orderMapper;
    private final GdShopOrderItemMapper itemMapper;
    private final GdShopLogisticsMapper logisticsMapper;
    private final GdShopCategoryMapper categoryMapper;
    private final GdPaymentOrderMapper payOrderMapper;
    private final BalanceService balanceService;
    private final NotifyService notifyService;
    private final ConfigService configService;
    private final ComplianceService complianceService;
    private final PaymentCenterService paymentCenter;

    @Data public static class Line { private Long skuId; private Integer quantity; }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    // ==================== 商品 ====================
    public List<GdShopSku> skus(Long goodsId) {
        return skuMapper.selectList(new LambdaQueryWrapper<GdShopSku>().eq(GdShopSku::getGoodsId, goodsId).orderByAsc(GdShopSku::getSort).orderByAsc(GdShopSku::getId));
    }

    public void fillGoods(List<GdShopGoods> l, boolean withSkus) {
        if (l.isEmpty()) return;
        Map<Long, String> cats = categoryMapper.selectList(null).stream().collect(Collectors.toMap(GdShopCategory::getId, GdShopCategory::getName));
        for (GdShopGoods g : l) {
            g.setCategoryName(cats.get(g.getCategoryId()));
            if (withSkus) g.setSkus(skus(g.getId()));
        }
    }

    /** 保存规格：按提交的列表覆盖（已有 id 的更新，其余新增，未提交的删除），并汇总起售价与总库存 */
    @Transactional(rollbackFor = Exception.class)
    public void saveSkus(GdShopGoods g, List<GdShopSku> list) {
        if (list == null || list.isEmpty()) throw new BizException("请至少添加一个规格");
        Set<String> names = new HashSet<>();
        for (GdShopSku s : list) {
            if (blank(s.getSpecName())) throw new BizException("规格名称不能为空");
            if (!names.add(s.getSpecName().trim())) throw new BizException("规格【" + s.getSpecName() + "】重复");
            if (s.getPrice() == null || s.getPrice().signum() <= 0) throw new BizException("规格【" + s.getSpecName() + "】价格需大于 0");
            if (s.getStock() == null || s.getStock() < 0) throw new BizException("规格【" + s.getSpecName() + "】库存不能为负");
        }
        Set<Long> keep = list.stream().map(GdShopSku::getId).filter(Objects::nonNull).collect(Collectors.toSet());
        for (GdShopSku old : skus(g.getId())) if (!keep.contains(old.getId())) skuMapper.deleteById(old.getId());
        int i = 0;
        for (GdShopSku s : list) {
            s.setGoodsId(g.getId()); s.setSpecName(s.getSpecName().trim()); s.setSort(++i);
            GdShopSku exist = s.getId() == null ? null : skuMapper.selectById(s.getId());
            if (exist != null && exist.getGoodsId().equals(g.getId())) {
                // 保留实时已售数量，避免编辑规格改价时把 soldCount 覆写归零
                s.setSoldCount(exist.getSoldCount() == null ? 0 : exist.getSoldCount());
                skuMapper.updateById(s);
            } else {
                s.setId(null); s.setSoldCount(0); skuMapper.insert(s);
            }
        }
        refreshGoods(g.getId());
    }

    private void refreshGoods(Long goodsId) {
        List<GdShopSku> l = skus(goodsId);
        BigDecimal min = l.stream().map(GdShopSku::getPrice).min(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
        int stock = l.stream().mapToInt(s -> s.getStock() == null ? 0 : s.getStock()).sum();
        goodsMapper.update(null, new LambdaUpdateWrapper<GdShopGoods>().eq(GdShopGoods::getId, goodsId).set(GdShopGoods::getPrice, min).set(GdShopGoods::getStock, stock));
    }

    public GdShopGoods onSaleGoods(Long id) {
        GdShopGoods g = goodsMapper.selectById(id);
        if (g == null || g.getStatus() != G_ON) throw new BizException("商品已下架");
        return g;
    }

    // ==================== 购物车 ====================
    public List<GdShopCart> cart(Long memberId) {
        List<GdShopCart> l = cartMapper.selectList(new LambdaQueryWrapper<GdShopCart>().eq(GdShopCart::getMemberId, memberId).orderByDesc(GdShopCart::getId));
        if (l.isEmpty()) return l;
        Set<Long> gids = l.stream().map(GdShopCart::getGoodsId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> sids = l.stream().map(GdShopCart::getSkuId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, GdShopGoods> gMap = gids.isEmpty() ? Map.of() : goodsMapper.selectBatchIds(gids).stream().collect(Collectors.toMap(GdShopGoods::getId, x -> x));
        Map<Long, GdShopSku> sMap = sids.isEmpty() ? Map.of() : skuMapper.selectBatchIds(sids).stream().collect(Collectors.toMap(GdShopSku::getId, x -> x));
        for (GdShopCart c : l) {
            GdShopGoods g = gMap.get(c.getGoodsId());
            GdShopSku s = sMap.get(c.getSkuId());
            c.setGoodsName(g == null ? "商品已删除" : g.getName()); c.setCover(g == null ? null : g.getCover());
            c.setSpecName(s == null ? null : s.getSpecName()); c.setPrice(s == null ? null : s.getPrice()); c.setStock(s == null ? 0 : s.getStock());
            c.setValid(g != null && s != null && g.getStatus() == G_ON && s.getStock() > 0);
        }
        return l;
    }

    /** 批量勾选/取消勾选购物车条目（单条 SQL 替代前端 N 次并发 PUT） */
    public void checkAllCart(Long memberId, List<Long> ids, int checked) {
        int val = checked == 1 ? 1 : 0;
        LambdaUpdateWrapper<GdShopCart> uw = new LambdaUpdateWrapper<GdShopCart>()
                .eq(GdShopCart::getMemberId, memberId)
                .set(GdShopCart::getChecked, val);
        if (ids != null && !ids.isEmpty()) uw.in(GdShopCart::getId, ids);
        cartMapper.update(null, uw);
    }

    @Transactional(rollbackFor = Exception.class)
    public void addCart(Long memberId, Long skuId, int qty) {
        if (qty < 1) throw new BizException("数量至少为 1");
        GdShopSku s = skuMapper.selectById(skuId);
        if (s == null) throw new BizException("请选择规格");
        onSaleGoods(s.getGoodsId());
        GdShopCart c = cartMapper.selectOne(new LambdaQueryWrapper<GdShopCart>().eq(GdShopCart::getMemberId, memberId).eq(GdShopCart::getSkuId, skuId).last("limit 1"));
        int total = qty + (c == null ? 0 : c.getQuantity());
        if (total > s.getStock()) throw new BizException("库存不足，最多还能加 " + Math.max(0, s.getStock() - (c == null ? 0 : c.getQuantity())) + " 件");
        if (c == null) {
            if (cartMapper.selectCount(new LambdaQueryWrapper<GdShopCart>().eq(GdShopCart::getMemberId, memberId)) >= 50) throw new BizException("购物车最多 50 种商品");
            c = new GdShopCart(); c.setMemberId(memberId); c.setGoodsId(s.getGoodsId()); c.setSkuId(skuId); c.setQuantity(qty); c.setChecked(1);
            cartMapper.insert(c);
        } else cartMapper.update(null, new LambdaUpdateWrapper<GdShopCart>().eq(GdShopCart::getId, c.getId()).set(GdShopCart::getQuantity, total).set(GdShopCart::getChecked, 1));
    }

    public void updateCart(Long memberId, Long id, Integer qty, Integer checked) {
        GdShopCart c = cartMapper.selectById(id);
        if (c == null || !c.getMemberId().equals(memberId)) throw new BizException("购物车商品不存在");
        if (qty != null) {
            GdShopSku s = skuMapper.selectById(c.getSkuId());
            if (qty < 1) throw new BizException("数量至少为 1");
            if (s != null && qty > s.getStock()) throw new BizException("库存仅剩 " + s.getStock() + " 件");
        }
        cartMapper.update(null, new LambdaUpdateWrapper<GdShopCart>().eq(GdShopCart::getId, id).set(qty != null, GdShopCart::getQuantity, qty).set(checked != null, GdShopCart::getChecked, checked));
    }

    public void removeCart(Long memberId, List<Long> ids) {
        if (ids == null || ids.isEmpty()) return;
        cartMapper.delete(new LambdaQueryWrapper<GdShopCart>().eq(GdShopCart::getMemberId, memberId).in(GdShopCart::getId, ids));
    }

    // ==================== 收货地址 ====================
    public List<GdShopAddress> addresses(Long memberId) {
        return addressMapper.selectList(new LambdaQueryWrapper<GdShopAddress>().eq(GdShopAddress::getMemberId, memberId).orderByDesc(GdShopAddress::getIsDefault).orderByDesc(GdShopAddress::getId));
    }

    @Transactional(rollbackFor = Exception.class)
    public GdShopAddress saveAddress(Long memberId, GdShopAddress a) {
        if (blank(a.getReceiver()) || blank(a.getPhone()) || blank(a.getDetail())) throw new BizException("请填写收货人、电话和详细地址");
        if (!a.getPhone().matches("^1\\d{10}$")) throw new BizException("手机号格式不正确");
        if (blank(a.getCity())) throw new BizException("请选择所在城市");
        if (a.getId() != null) {
            GdShopAddress old = addressMapper.selectById(a.getId());
            if (old == null || !old.getMemberId().equals(memberId)) throw new BizException("地址不存在");
        } else if (addressMapper.selectCount(new LambdaQueryWrapper<GdShopAddress>().eq(GdShopAddress::getMemberId, memberId)) >= 20) throw new BizException("最多保存 20 个地址");
        a.setMemberId(memberId);
        boolean first = addressMapper.selectCount(new LambdaQueryWrapper<GdShopAddress>().eq(GdShopAddress::getMemberId, memberId)) == 0;
        if (first) a.setIsDefault(1);
        if (Integer.valueOf(1).equals(a.getIsDefault()))
            addressMapper.update(null, new LambdaUpdateWrapper<GdShopAddress>().eq(GdShopAddress::getMemberId, memberId).set(GdShopAddress::getIsDefault, 0));
        else a.setIsDefault(0);
        if (a.getId() == null) addressMapper.insert(a); else addressMapper.updateById(a);
        return a;
    }

    public void removeAddress(Long memberId, Long id) {
        addressMapper.delete(new LambdaQueryWrapper<GdShopAddress>().eq(GdShopAddress::getId, id).eq(GdShopAddress::getMemberId, memberId));
    }

    // ==================== 结算与下单 ====================
    private List<Line> linesFromCart(Long memberId, List<Long> cartIds) {
        if (cartIds == null || cartIds.isEmpty()) throw new BizException("请选择要结算的商品");
        List<GdShopCart> cs = cartMapper.selectList(new LambdaQueryWrapper<GdShopCart>().eq(GdShopCart::getMemberId, memberId).in(GdShopCart::getId, cartIds));
        if (cs.isEmpty()) throw new BizException("购物车商品已失效，请刷新");
        List<Line> l = new ArrayList<>();
        for (GdShopCart c : cs) { Line x = new Line(); x.setSkuId(c.getSkuId()); x.setQuantity(c.getQuantity()); l.add(x); }
        return l;
    }

    /** 计算金额：返回明细与商品金额、运费、实付 */
    public Map<String, Object> preview(Long memberId, List<Long> cartIds, List<Line> lines) {
        List<Line> ls = lines != null && !lines.isEmpty() ? lines : linesFromCart(memberId, cartIds);
        List<GdShopOrderItem> items = new ArrayList<>();
        BigDecimal goodsAmount = BigDecimal.ZERO; int count = 0;
        Map<Long, Integer> merged = new LinkedHashMap<>();
        for (Line x : ls) {
            if (x.getSkuId() == null || x.getQuantity() == null || x.getQuantity() < 1) throw new BizException("商品数量有误");
            merged.merge(x.getSkuId(), x.getQuantity(), Integer::sum);
        }
        for (Map.Entry<Long, Integer> e : merged.entrySet()) {
            GdShopSku s = skuMapper.selectById(e.getKey());
            if (s == null) throw new BizException("商品规格已下架，请重新选择");
            GdShopGoods g = onSaleGoods(s.getGoodsId());
            if (e.getValue() > s.getStock()) throw new BizException("【" + g.getName() + " " + s.getSpecName() + "】库存不足，仅剩 " + s.getStock() + " 件");
            GdShopOrderItem it = new GdShopOrderItem();
            it.setGoodsId(g.getId()); it.setSkuId(s.getId()); it.setGoodsName(g.getName()); it.setSpecName(s.getSpecName()); it.setCover(g.getCover());
            it.setPrice(s.getPrice()); it.setQuantity(e.getValue()); it.setAmount(s.getPrice().multiply(BigDecimal.valueOf(e.getValue())));
            items.add(it); goodsAmount = goodsAmount.add(it.getAmount()); count += e.getValue();
        }
        BigDecimal freeLine = new BigDecimal(configService.get("gd.shop.freeFreight", "199"));
        BigDecimal freight = goodsAmount.compareTo(freeLine) >= 0 ? BigDecimal.ZERO : new BigDecimal(configService.get("gd.shop.freight", "10"));
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("items", items); r.put("goodsAmount", goodsAmount); r.put("freight", freight); r.put("payAmount", goodsAmount.add(freight));
        r.put("itemCount", count); r.put("freeFreight", freeLine);
        return r;
    }

    /** 下单即锁库存（条件扣减），超时未支付或取消时释放 */
    @Transactional(rollbackFor = Exception.class)
    @SuppressWarnings("unchecked")
    public GdShopOrder create(Long memberId, List<Long> cartIds, List<Line> lines, Long addressId, String remark) {
        GdShopAddress a = addressId == null ? null : addressMapper.selectById(addressId);
        if (a == null || !a.getMemberId().equals(memberId)) throw new BizException("请选择收货地址");
        complianceService.check(remark);
        Map<String, Object> p = preview(memberId, cartIds, lines);
        List<GdShopOrderItem> items = (List<GdShopOrderItem>) p.get("items");
        // 按 skuId 升序锁行扣减，避免多 SKU 交叉并发下单触发死锁
        List<GdShopOrderItem> sorted = new ArrayList<>(items);
        sorted.sort(Comparator.comparing(GdShopOrderItem::getSkuId));
        Map<Long, Integer> goodsQty = new TreeMap<>();
        for (GdShopOrderItem it : sorted) {
            int n = skuMapper.update(null, new LambdaUpdateWrapper<GdShopSku>().eq(GdShopSku::getId, it.getSkuId()).ge(GdShopSku::getStock, it.getQuantity())
                    .setSql("stock = stock - " + it.getQuantity()));
            if (n == 0) throw new BizException("【" + it.getGoodsName() + "】库存不足，请重新下单");
            goodsQty.merge(it.getGoodsId(), it.getQuantity(), Integer::sum);
        }
        for (Map.Entry<Long, Integer> ge : goodsQty.entrySet()) {
            goodsMapper.update(null, new LambdaUpdateWrapper<GdShopGoods>().eq(GdShopGoods::getId, ge.getKey())
                    .setSql("stock = GREATEST(0, stock - " + ge.getValue() + ")"));
        }
        GdShopOrder o = new GdShopOrder();
        o.setOrderNo("S" + LocalDateTime.now().format(NO) + String.format("%04d", java.util.concurrent.ThreadLocalRandom.current().nextInt(10000)));
        o.setMemberId(memberId); o.setGoodsAmount((BigDecimal) p.get("goodsAmount")); o.setFreight((BigDecimal) p.get("freight")); o.setPayAmount((BigDecimal) p.get("payAmount"));
        o.setItemCount((Integer) p.get("itemCount"));
        String summary = items.get(0).getGoodsName() + (items.size() > 1 ? " 等 " + items.size() + " 种" : "");
        o.setGoodsSummary(summary.length() > 100 ? summary.substring(0, 100) : summary);
        o.setReceiver(a.getReceiver()); o.setReceiverPhone(a.getPhone());
        o.setReceiverAddress(Objects.toString(a.getProvince(), "") + Objects.toString(a.getCity(), "") + Objects.toString(a.getDistrict(), "") + " " + a.getDetail());
        o.setRemark(remark); o.setStatus(S_UNPAID);
        orderMapper.insert(o);
        for (GdShopOrderItem it : items) { it.setOrderId(o.getId()); itemMapper.insert(it); }
        if (cartIds != null && !cartIds.isEmpty()) removeCart(memberId, cartIds);
        o.setItems(items);
        return o;
    }

    private GdShopOrder order(Long id) {
        GdShopOrder o = orderMapper.selectById(id);
        if (o == null) throw new BizException("订单不存在");
        return o;
    }

    private int payMinutes() { return (int) configService.getLong("gd.shop.payMinutes", 30L); }

    @Transactional(rollbackFor = Exception.class)
    public GdShopOrder pay(String orderNo, Long memberId, int channel) {
        GdShopOrder o = orderMapper.selectOne(new LambdaQueryWrapper<GdShopOrder>().eq(GdShopOrder::getOrderNo, orderNo));
        if (o == null || !o.getMemberId().equals(memberId)) throw new BizException("订单不存在");
        if (o.getStatus() != S_UNPAID) throw new BizException("订单不是待支付状态");
        if (o.getCreateTime() != null && o.getCreateTime().isBefore(LocalDateTime.now().minusMinutes(payMinutes()))) throw new BizException("订单已超时，请重新下单");
        if (channel == BalanceService.CH_BALANCE) balanceService.pay(memberId, o.getPayAmount(), BalanceService.T_SHOP, orderNo, "供应商城：" + o.getGoodsSummary());
        String tx = (channel == BalanceService.CH_BALANCE ? "BAL" : "MOCK") + System.currentTimeMillis();
        int n = orderMapper.update(null, new LambdaUpdateWrapper<GdShopOrder>().eq(GdShopOrder::getId, o.getId()).eq(GdShopOrder::getStatus, S_UNPAID)
                .set(GdShopOrder::getStatus, S_WAIT_SHIP).set(GdShopOrder::getPayChannel, channel).set(GdShopOrder::getPayTime, LocalDateTime.now()).set(GdShopOrder::getTransactionNo, tx));
        if (n == 0) throw new BizException("订单已处理");
        for (GdShopOrderItem it : items(o.getId())) {
            skuMapper.update(null, new LambdaUpdateWrapper<GdShopSku>().eq(GdShopSku::getId, it.getSkuId()).setSql("sold_count = IFNULL(sold_count,0) + " + it.getQuantity()));
            goodsMapper.update(null, new LambdaUpdateWrapper<GdShopGoods>().eq(GdShopGoods::getId, it.getGoodsId()).setSql("sold_count = IFNULL(sold_count,0) + " + it.getQuantity()));
        }
        paymentCenter.recordPaid("P" + orderNo, PAY_BIZ_SHOP, o.getId(), "供应商城：" + o.getGoodsSummary(),
                memberId, o.getPayAmount(), BigDecimal.ZERO, o.getPayAmount(), null, channel, tx, false, true);
        trace(o.getId(), "订单已支付，等待仓库发货", null);
        notifyService.send(memberId, NotifyService.TYPE_SYSTEM, "商城订单支付成功", "【" + o.getGoodsSummary() + "】¥" + BalanceService.money(o.getPayAmount()) + "，我们会尽快为你发货", o.getId(), false);
        return orderMapper.selectById(o.getId());
    }

    public List<GdShopOrderItem> items(Long orderId) {
        return itemMapper.selectList(new LambdaQueryWrapper<GdShopOrderItem>().eq(GdShopOrderItem::getOrderId, orderId).orderByAsc(GdShopOrderItem::getId));
    }

    public List<GdShopLogistics> logistics(Long orderId) {
        return logisticsMapper.selectList(new LambdaQueryWrapper<GdShopLogistics>().eq(GdShopLogistics::getOrderId, orderId).orderByDesc(GdShopLogistics::getTraceTime).orderByDesc(GdShopLogistics::getId));
    }

    public void trace(Long orderId, String content, String location) {
        GdShopLogistics t = new GdShopLogistics();
        t.setOrderId(orderId); t.setContent(content); t.setLocation(location); t.setTraceTime(LocalDateTime.now());
        logisticsMapper.insert(t);
    }

    public GdShopOrder detail(Long id, Long memberId) {
        GdShopOrder o = order(id);
        if (memberId != null && !o.getMemberId().equals(memberId)) throw new BizException("订单不存在");
        o.setItems(items(id)); o.setLogistics(logistics(id));
        return o;
    }

    private void restoreStock(Long orderId, boolean wasPaid) {
        for (GdShopOrderItem it : items(orderId)) {
            skuMapper.update(null, new LambdaUpdateWrapper<GdShopSku>().eq(GdShopSku::getId, it.getSkuId())
                    .setSql("stock = stock + " + it.getQuantity() + (wasPaid ? ", sold_count = GREATEST(0, IFNULL(sold_count,0) - " + it.getQuantity() + ")" : "")));
            goodsMapper.update(null, new LambdaUpdateWrapper<GdShopGoods>().eq(GdShopGoods::getId, it.getGoodsId())
                    .setSql("stock = stock + " + it.getQuantity() + (wasPaid ? ", sold_count = GREATEST(0, IFNULL(sold_count,0) - " + it.getQuantity() + ")" : "")));
        }
    }

    private void refundMoney(GdShopOrder o, String reason) {
        if (Integer.valueOf(BalanceService.CH_BALANCE).equals(o.getPayChannel()))
            balanceService.change(o.getMemberId(), o.getPayAmount(), BalanceService.T_RETURN, o.getOrderNo(), "商城退款：" + o.getGoodsSummary());
        paymentCenter.recordRefund("P" + o.getOrderNo(), reason);
    }

    /** 会员取消：待支付直接取消；待发货自动退款 */
    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, Long memberId, String reason) {
        GdShopOrder o = order(id);
        if (!o.getMemberId().equals(memberId)) throw new BizException("订单不存在");
        String r = blank(reason) ? "买家取消" : reason;
        if (o.getStatus() == S_UNPAID) {
            int n = orderMapper.update(null, new LambdaUpdateWrapper<GdShopOrder>().eq(GdShopOrder::getId, id).eq(GdShopOrder::getStatus, S_UNPAID)
                    .set(GdShopOrder::getStatus, S_CANCELED).set(GdShopOrder::getCancelReason, r));
            if (n == 0) throw new BizException("订单状态已变化，请刷新");
            restoreStock(id, false);
        } else if (o.getStatus() == S_WAIT_SHIP) {
            refund(o, r);
        } else throw new BizException(o.getStatus() == S_SHIPPED ? "订单已发货，请收货后联系客服处理" : "当前状态不能取消");
    }

    private void refund(GdShopOrder o, String reason) {
        int n = orderMapper.update(null, new LambdaUpdateWrapper<GdShopOrder>().eq(GdShopOrder::getId, o.getId()).eq(GdShopOrder::getStatus, o.getStatus())
                .set(GdShopOrder::getStatus, S_REFUNDED).set(GdShopOrder::getCancelReason, reason).set(GdShopOrder::getRefundTime, LocalDateTime.now()));
        if (n == 0) throw new BizException("订单状态已变化，请刷新");
        restoreStock(o.getId(), true);
        refundMoney(o, reason);
        trace(o.getId(), "订单已退款：" + reason, null);
        notifyService.send(o.getMemberId(), NotifyService.TYPE_SYSTEM, "商城订单已退款", "【" + o.getGoodsSummary() + "】¥" + BalanceService.money(o.getPayAmount())
                + (Integer.valueOf(BalanceService.CH_BALANCE).equals(o.getPayChannel()) ? " 已退回余额" : " 已原路退回"), o.getId(), true);
    }

    /** 后台退款：待发货、已发货、已完成均可（已发货/完成视为售后退货退款） */
    @Transactional(rollbackFor = Exception.class)
    public void adminRefund(Long id, String reason) {
        GdShopOrder o = order(id);
        if (o.getStatus() != S_WAIT_SHIP && o.getStatus() != S_SHIPPED && o.getStatus() != S_DONE) throw new BizException("只有已支付的订单可以退款");
        refund(o, "平台退款：" + reason);
    }

    @Transactional(rollbackFor = Exception.class)
    public void ship(Long id, String company, String no, String operator) {
        if (blank(company) || blank(no)) throw new BizException("请填写快递公司和快递单号");
        GdShopOrder o = order(id);
        int n = orderMapper.update(null, new LambdaUpdateWrapper<GdShopOrder>().eq(GdShopOrder::getId, id).eq(GdShopOrder::getStatus, S_WAIT_SHIP)
                .set(GdShopOrder::getStatus, S_SHIPPED).set(GdShopOrder::getExpressCompany, company.trim()).set(GdShopOrder::getExpressNo, no.trim()).set(GdShopOrder::getShipTime, LocalDateTime.now()));
        if (n == 0) throw new BizException("只有待发货的订单可以发货");
        trace(id, "仓库已发货，" + company.trim() + " 运单号 " + no.trim(), "南京供应链仓");
        notifyService.send(o.getMemberId(), NotifyService.TYPE_SYSTEM, "商城订单已发货", "【" + o.getGoodsSummary() + "】已交给 " + company.trim() + "，运单号 " + no.trim(), id, true);
    }

    /** 后台修改物流信息（发错单号等） */
    public void updateExpress(Long id, String company, String no) {
        GdShopOrder o = order(id);
        if (o.getStatus() != S_SHIPPED) throw new BizException("只有已发货的订单可以修改物流");
        orderMapper.update(null, new LambdaUpdateWrapper<GdShopOrder>().eq(GdShopOrder::getId, id).set(GdShopOrder::getExpressCompany, company).set(GdShopOrder::getExpressNo, no));
        trace(id, "物流信息已更新：" + company + " " + no, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public void receive(Long id, Long memberId) {
        GdShopOrder o = order(id);
        if (memberId != null && !o.getMemberId().equals(memberId)) throw new BizException("订单不存在");
        int n = orderMapper.update(null, new LambdaUpdateWrapper<GdShopOrder>().eq(GdShopOrder::getId, id).eq(GdShopOrder::getStatus, S_SHIPPED)
                .set(GdShopOrder::getStatus, S_DONE).set(GdShopOrder::getReceiveTime, LocalDateTime.now()));
        if (n == 0) throw new BizException("只有已发货的订单可以确认收货");
        trace(id, memberId == null ? "超时自动确认收货" : "买家已确认收货", null);
    }

    /** 定时任务：关闭超时未支付（释放库存）、发货超过 N 天自动收货 */
    @Transactional(rollbackFor = Exception.class)
    public int expire() {
        int a = 0;
        LocalDateTime now = LocalDateTime.now();
        for (GdShopOrder o : orderMapper.selectList(new LambdaQueryWrapper<GdShopOrder>().eq(GdShopOrder::getStatus, S_UNPAID).lt(GdShopOrder::getCreateTime, now.minusMinutes(payMinutes())))) {
            int n = orderMapper.update(null, new LambdaUpdateWrapper<GdShopOrder>().eq(GdShopOrder::getId, o.getId()).eq(GdShopOrder::getStatus, S_UNPAID)
                    .set(GdShopOrder::getStatus, S_CANCELED).set(GdShopOrder::getCancelReason, "超时未支付"));
            if (n > 0) { restoreStock(o.getId(), false); a++; }
        }
        long days = configService.getLong("gd.shop.autoReceiveDays", 10L);
        for (GdShopOrder o : orderMapper.selectList(new LambdaQueryWrapper<GdShopOrder>().eq(GdShopOrder::getStatus, S_SHIPPED).lt(GdShopOrder::getShipTime, now.minusDays(days)))) {
            receive(o.getId(), null); a++;
        }
        return a;
    }
}
