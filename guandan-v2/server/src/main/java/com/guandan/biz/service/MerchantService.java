package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** 第三方商家：入驻审核、商品、下单核销、按月结算分账 */
@Service
@RequiredArgsConstructor
public class MerchantService {
    public static final int M_PENDING = 0, M_ACTIVE = 1, M_REJECTED = 2, M_CLOSED = 3;
    public static final int V_UNUSED = 0, V_USED = 1, V_REFUNDED = 2;
    private static final DateTimeFormatter NO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final GdMerchantMapper merchantMapper;
    private final GdMerchantGoodsMapper goodsMapper;
    private final GdGoodsOrderMapper orderMapper;
    private final GdSettlementMapper settlementMapper;
    private final BalanceService balanceService;
    private final NotifyService notifyService;
    private final ComplianceService complianceService;
    private final ConfigService configService;
    private final NameHelper nameHelper;
    private final GdPaymentOrderMapper payOrderMapper;
    private final GdMemberCouponMapper couponMapper;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy
    private V25BizService v25BizService;
    public static final int TYPE_SHOP = 1, TYPE_BASE = 2;

    public GdMerchant merchant(Long id) {
        GdMerchant m = merchantMapper.selectById(id);
        if (m == null) throw new BizException("商家不存在");
        return m;
    }

    /** 我负责的商家（最近一条申请） */
    public GdMerchant mine(Long memberId) {
        return merchantMapper.selectOne(new LambdaQueryWrapper<GdMerchant>().eq(GdMerchant::getOwnerId, memberId).orderByDesc(GdMerchant::getId).last("limit 1"));
    }

    public GdMerchant myActive(Long memberId) {
        GdMerchant m = mine(memberId);
        if (m == null || m.getStatus() != M_ACTIVE) throw new BizException(403, "您还不是已入驻商家");
        return m;
    }

    /** H5 入驻申请（被驳回后可重新提交） */
    public GdMerchant apply(Long memberId, GdMerchant in) {
        GdMerchant cur = mine(memberId);
        if (cur != null && (cur.getStatus() == M_PENDING || cur.getStatus() == M_ACTIVE)) throw new BizException(cur.getStatus() == M_PENDING ? "您的入驻申请正在审核中" : "您已是入驻商家");
        if (blank(in.getName()) || blank(in.getContact()) || blank(in.getPhone())) throw new BizException("请填写商家名称、联系人和电话");
        complianceService.check(in.getName(), in.getIntro());
        GdMerchant m = new GdMerchant();
        m.setName(in.getName().trim()); m.setCategory(in.getCategory() == null ? 4 : in.getCategory()); m.setLogo(in.getLogo());
        m.setContact(in.getContact()); m.setPhone(in.getPhone()); m.setCity(in.getCity()); m.setAddress(in.getAddress());
        m.setBaseId(in.getBaseId()); m.setIntro(in.getIntro()); m.setLicenseImg(in.getLicenseImg()); m.setSettleAccount(in.getSettleAccount());
        m.setOwnerId(memberId); m.setStatus(M_PENDING);
        m.setCommissionRate(BigDecimal.valueOf(configService.getLong("gd.merchant.commission", 10)));
        merchantMapper.insert(m);
        return m;
    }

    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, boolean pass, String remark) {
        GdMerchant m = merchant(id);
        if (m.getStatus() != M_PENDING) throw new BizException("该申请已审核");
        merchantMapper.update(null, new LambdaUpdateWrapper<GdMerchant>().eq(GdMerchant::getId, id)
                .set(GdMerchant::getStatus, pass ? M_ACTIVE : M_REJECTED).set(GdMerchant::getAuditRemark, remark).set(GdMerchant::getAuditTime, LocalDateTime.now()));
        if (m.getOwnerId() != null) notifyService.send(m.getOwnerId(), NotifyService.TYPE_AUDIT, pass ? "商家入驻审核通过" : "商家入驻未通过",
                pass ? "你的商家【" + m.getName() + "】已通过审核，可在“我的 → 商家工作台”上架商品、核销订单" : "你的商家【" + m.getName() + "】未通过审核：" + (remark == null ? "" : remark) + "，修改后可重新提交", id, true);
    }

    /** 商家在 H5 新增/修改商品，提交后需平台审核 */
    public GdMerchantGoods saveGoods(Long memberId, GdMerchantGoods g) {
        GdMerchant m = myActive(memberId);
        if (blank(g.getName()) || g.getPrice() == null || g.getPrice().signum() <= 0) throw new BizException("请填写商品名称和售价");
        complianceService.check(g.getName(), g.getDescription());
        if (g.getId() != null) {
            GdMerchantGoods old = goodsMapper.selectById(g.getId());
            if (old == null || !old.getMerchantId().equals(m.getId())) throw new BizException("商品不存在");
        }
        g.setMerchantId(m.getId()); g.setAuditStatus(0); g.setAuditRemark(null); g.setSoldCount(null);
        if (g.getStock() == null) g.setStock(0);
        if (g.getValidDays() == null) g.setValidDays(30);
        if (g.getStatus() == null) g.setStatus(0);
        if (g.getId() == null) { g.setSoldCount(0); goodsMapper.insert(g); } else goodsMapper.updateById(g);
        return g;
    }

    public void toggleGoods(Long memberId, Long goodsId, int status) {
        GdMerchant m = myActive(memberId);
        int n = goodsMapper.update(null, new LambdaUpdateWrapper<GdMerchantGoods>().eq(GdMerchantGoods::getId, goodsId).eq(GdMerchantGoods::getMerchantId, m.getId()).set(GdMerchantGoods::getStatus, status));
        if (n == 0) throw new BizException("商品不存在");
    }

    public void auditGoods(Long id, boolean pass, String remark) {
        GdMerchantGoods g = goodsMapper.selectById(id);
        if (g == null) throw new BizException("商品不存在");
        goodsMapper.update(null, new LambdaUpdateWrapper<GdMerchantGoods>().eq(GdMerchantGoods::getId, id).set(GdMerchantGoods::getAuditStatus, pass ? 1 : 2).set(GdMerchantGoods::getAuditRemark, remark));
        GdMerchant m = merchantMapper.selectById(g.getMerchantId());
        if (m != null && m.getOwnerId() != null) notifyService.send(m.getOwnerId(), NotifyService.TYPE_AUDIT, pass ? "商品审核通过" : "商品审核未通过",
                "商品【" + g.getName() + "】" + (pass ? "已通过审核并上架展示" : "未通过审核：" + (remark == null ? "" : remark)), id, false);
    }

    /** 商城：已入驻商家 + 已审核上架商品；baseId 不为空时只看在该基地核销的商家（含基地自营） */
    public List<Map<String, Object>> mall() { return mall(null); }

    public List<Map<String, Object>> mall(Long baseId) {
        List<GdMerchant> ms = merchantMapper.selectList(new LambdaQueryWrapper<GdMerchant>().eq(GdMerchant::getStatus, M_ACTIVE).eq(baseId != null, GdMerchant::getBaseId, baseId).orderByAsc(GdMerchant::getId));
        nameHelper.bases(ms, GdMerchant::getBaseId, GdMerchant::setBaseName);
        List<GdMerchantGoods> gs = ms.isEmpty() ? List.of() : goodsMapper.selectList(onSale().in(GdMerchantGoods::getMerchantId, ms.stream().map(GdMerchant::getId).toList()));
        Map<Long, List<GdMerchantGoods>> by = gs.stream().collect(Collectors.groupingBy(GdMerchantGoods::getMerchantId));
        List<Map<String, Object>> r = new ArrayList<>();
        for (GdMerchant m : ms) {
            List<GdMerchantGoods> l = by.getOrDefault(m.getId(), List.of());
            if (l.isEmpty()) continue;
            m.setSettleAccount(null);
            r.add(Map.of("merchant", m, "goods", l));
        }
        return r;
    }

    private LambdaQueryWrapper<GdMerchantGoods> onSale() {
        return new LambdaQueryWrapper<GdMerchantGoods>().eq(GdMerchantGoods::getStatus, 0).eq(GdMerchantGoods::getAuditStatus, 1).orderByAsc(GdMerchantGoods::getSort).orderByDesc(GdMerchantGoods::getSoldCount);
    }

    public Map<String, Object> goodsDetail(Long id) {
        GdMerchantGoods g = goodsMapper.selectById(id);
        if (g == null || g.getAuditStatus() != 1) throw new BizException("商品不存在或未上架");
        GdMerchant m = merchant(g.getMerchantId());
        nameHelper.bases(new ArrayList<>(List.of(m)), GdMerchant::getBaseId, GdMerchant::setBaseName);
        m.setSettleAccount(null); m.setCommissionRate(null);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("goods", g); r.put("merchant", m);
        r.put("others", goodsMapper.selectList(onSale().eq(GdMerchantGoods::getMerchantId, m.getId()).ne(GdMerchantGoods::getId, id).last("limit 4")));
        return r;
    }

    public GdGoodsOrder createOrder(Long memberId, Long goodsId, Integer qty) { return createOrder(memberId, goodsId, qty, null, null); }

    /** 下单：可叠加立减券（同叠加组互斥，规则同赛事报名），支付时才真正占用券 */
    public GdGoodsOrder createOrder(Long memberId, Long goodsId, Integer qty, List<Long> couponIds, String remark) {
        int q = qty == null || qty < 1 ? 1 : Math.min(qty, 20);
        GdMerchantGoods g = goodsMapper.selectById(goodsId);
        if (g == null || g.getStatus() != 0 || g.getAuditStatus() != 1) throw new BizException("商品不存在或已下架");
        GdMerchant m = merchant(g.getMerchantId());
        if (m.getStatus() != M_ACTIVE) throw new BizException("商家暂停营业");
        if (g.getStock() == null || g.getStock() < q) throw new BizException("库存不足");
        GdGoodsOrder o = new GdGoodsOrder();
        o.setOrderNo("G" + LocalDateTime.now().format(NO) + String.format("%04d", new Random().nextInt(10000)));
        o.setMemberId(memberId); o.setMerchantId(m.getId()); o.setGoodsId(g.getId()); o.setGoodsName(g.getName());
        o.setQuantity(q); o.setAmount(g.getPrice().multiply(BigDecimal.valueOf(q))); o.setPayStatus(0); o.setVerifyStatus(V_UNUSED);
        BigDecimal disc = couponIds == null || couponIds.isEmpty() ? BigDecimal.ZERO : v25BizService.calcCouponDiscount(memberId, couponIds, o.getAmount());
        if (disc.compareTo(o.getAmount()) >= 0) disc = o.getAmount().subtract(new BigDecimal("0.01")).max(BigDecimal.ZERO);
        o.setDiscountAmount(disc); o.setPayAmount(o.getAmount().subtract(disc));
        o.setCouponIds(disc.signum() > 0 ? couponIds.stream().distinct().map(String::valueOf).collect(Collectors.joining(",")) : null);
        o.setBaseId(m.getBaseId()); o.setRemark(remark);
        orderMapper.insert(o);
        return o;
    }

    /** 支付：channel 1 模拟支付 / 4 余额支付 */
    @Transactional(rollbackFor = Exception.class)
    public GdGoodsOrder pay(String orderNo, Long memberId, int channel) {
        GdGoodsOrder o = orderMapper.selectOne(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getOrderNo, orderNo));
        if (o == null || !o.getMemberId().equals(memberId)) throw new BizException("订单不存在");
        if (o.getPayStatus() != 0) throw new BizException("订单状态不是待支付");
        GdMerchantGoods g = goodsMapper.selectById(o.getGoodsId());
        int s = goodsMapper.update(null, new LambdaUpdateWrapper<GdMerchantGoods>().eq(GdMerchantGoods::getId, o.getGoodsId()).ge(GdMerchantGoods::getStock, o.getQuantity())
                .setSql("stock = stock - " + o.getQuantity() + ", sold_count = IFNULL(sold_count,0) + " + o.getQuantity()));
        if (s == 0) throw new BizException("库存不足");
        if (!blank(o.getCouponIds())) for (String cid : o.getCouponIds().split(",")) {
            int u = couponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getId, Long.valueOf(cid.trim())).eq(GdMemberCoupon::getMemberId, memberId).eq(GdMemberCoupon::getStatus, 0)
                    .set(GdMemberCoupon::getStatus, 1).set(GdMemberCoupon::getUseTime, LocalDateTime.now()));
            if (u == 0) throw new BizException("所选优惠券已被使用，请重新下单");
        }
        BigDecimal payAmt = payAmount(o);
        if (channel == BalanceService.CH_BALANCE) balanceService.pay(memberId, payAmt, BalanceService.T_GOODS, orderNo, "商品：" + o.getGoodsName() + " ×" + o.getQuantity());
        String code = newCode();
        int n = orderMapper.update(null, new LambdaUpdateWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getId, o.getId()).eq(GdGoodsOrder::getPayStatus, 0)
                .set(GdGoodsOrder::getPayStatus, 1).set(GdGoodsOrder::getPayChannel, channel).set(GdGoodsOrder::getPayTime, LocalDateTime.now())
                .set(GdGoodsOrder::getTransactionNo, (channel == BalanceService.CH_BALANCE ? "BAL" : "MOCK") + System.currentTimeMillis())
                .set(GdGoodsOrder::getVerifyCode, code).set(GdGoodsOrder::getExpireTime, LocalDateTime.now().plusDays(g == null || g.getValidDays() == null ? 30 : g.getValidDays())));
        if (n == 0) throw new BizException("订单已处理");
        GdGoodsOrder after = orderMapper.selectById(o.getId());
        // 记入统一支付流水（与赛事报名共用“支付与退款”）
        GdPaymentOrder po = new GdPaymentOrder();
        po.setOrderNo("P" + orderNo); po.setBizType(2); po.setBizId(o.getId()); po.setBizTitle(o.getGoodsName() + " ×" + o.getQuantity());
        po.setMemberId(memberId); po.setFeeAmount(o.getAmount()); po.setDiscountAmount(o.getDiscountAmount() == null ? BigDecimal.ZERO : o.getDiscountAmount());
        po.setPayAmount(payAmt); po.setCouponIds(o.getCouponIds()); po.setPayStatus(1); po.setPayChannel(channel);
        po.setTransactionId(after.getTransactionNo()); po.setPayTime(LocalDateTime.now());
        payOrderMapper.insert(po);
        notifyService.send(memberId, NotifyService.TYPE_SYSTEM, "购买成功", "【" + o.getGoodsName() + "】核销码 " + code + "，到店出示即可使用，有效期至 " + after.getExpireTime().toLocalDate(), o.getId(), true);
        return after;
    }

    public static BigDecimal payAmount(GdGoodsOrder o) { return o.getPayAmount() != null ? o.getPayAmount() : o.getAmount(); }

    private String newCode() {
        Random r = new Random();
        for (int i = 0; i < 10; i++) {
            String c = String.format("%08d", r.nextInt(100_000_000));
            if (orderMapper.selectCount(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getVerifyCode, c)) == 0) return c;
        }
        throw new BizException("系统繁忙，请重试");
    }

    /** 退款：未核销的已支付订单，原路退回（余额支付退回余额） */
    @Transactional(rollbackFor = Exception.class)
    public void refund(Long orderId, Long memberId, String reason) {
        GdGoodsOrder o = orderMapper.selectById(orderId);
        if (o == null || (memberId != null && !o.getMemberId().equals(memberId))) throw new BizException("订单不存在");
        int n = orderMapper.update(null, new LambdaUpdateWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getId, orderId).eq(GdGoodsOrder::getPayStatus, 1).eq(GdGoodsOrder::getVerifyStatus, V_UNUSED)
                .set(GdGoodsOrder::getPayStatus, 3).set(GdGoodsOrder::getVerifyStatus, V_REFUNDED).set(GdGoodsOrder::getRefundReason, reason));
        if (n == 0) throw new BizException("只有已支付且未核销的订单可以退款");
        goodsMapper.update(null, new LambdaUpdateWrapper<GdMerchantGoods>().eq(GdMerchantGoods::getId, o.getGoodsId())
                .setSql("stock = stock + " + o.getQuantity() + ", sold_count = GREATEST(0, IFNULL(sold_count,0) - " + o.getQuantity() + ")"));
        if (Integer.valueOf(BalanceService.CH_BALANCE).equals(o.getPayChannel()))
            balanceService.change(o.getMemberId(), payAmount(o), BalanceService.T_RETURN, o.getOrderNo(), "商品退款：" + o.getGoodsName());
        if (!blank(o.getCouponIds())) for (String cid : o.getCouponIds().split(","))
            couponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getId, Long.valueOf(cid.trim())).set(GdMemberCoupon::getStatus, 0).set(GdMemberCoupon::getUseTime, null));
        payOrderMapper.update(null, new LambdaUpdateWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, "P" + o.getOrderNo())
                .set(GdPaymentOrder::getPayStatus, 3).set(GdPaymentOrder::getRefundTime, LocalDateTime.now()).set(GdPaymentOrder::getRefundReason, reason));
        notifyService.send(o.getMemberId(), NotifyService.TYPE_SYSTEM, "商品订单已退款", "【" + o.getGoodsName() + "】¥" + BalanceService.money(payAmount(o))
                + (Integer.valueOf(BalanceService.CH_BALANCE).equals(o.getPayChannel()) ? " 已退回余额" : " 已原路退回"), o.getId(), true);
    }

    public GdGoodsOrder byCode(String code, Long merchantId) { return byCode(code, merchantId, null); }

    /** 按核销码查订单：merchantId 限本店；baseId 限在本基地核销的商家（基地馆长核销用） */
    public GdGoodsOrder byCode(String code, Long merchantId, Long baseId) {
        if (blank(code)) throw new BizException("请输入核销码");
        GdGoodsOrder o = orderMapper.selectOne(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getVerifyCode, code.trim().toUpperCase()));
        if (o == null || (merchantId != null && !o.getMerchantId().equals(merchantId))) throw new BizException("核销码无效，或不是本店的订单");
        if (baseId != null && !baseId.equals(o.getBaseId())) throw new BizException(403, "只能核销在本基地使用的商家订单");
        nameHelper.members(new ArrayList<>(List.of(o)), GdGoodsOrder::getMemberId, GdGoodsOrder::setMemberName);
        return o;
    }

    /** 核销：merchantId 为空表示平台后台核销 */
    @Transactional(rollbackFor = Exception.class)
    public GdGoodsOrder verify(String code, Long merchantId, String operator) { return verify(code, merchantId, null, operator); }

    @Transactional(rollbackFor = Exception.class)
    public GdGoodsOrder verify(String code, Long merchantId, Long baseId, String operator) {
        GdGoodsOrder o = byCode(code, merchantId, baseId);
        if (o.getPayStatus() != 1 || o.getVerifyStatus() != V_UNUSED) throw new BizException(o.getVerifyStatus() == V_USED ? "该订单已核销" : "订单不可核销");
        if (o.getExpireTime() != null && o.getExpireTime().isBefore(LocalDateTime.now())) throw new BizException("订单已过期");
        GdMerchant m = merchant(o.getMerchantId());
        BigDecimal rate = m.getCommissionRate() == null ? BigDecimal.ZERO : m.getCommissionRate();
        BigDecimal commission = o.getAmount().multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        int n = orderMapper.update(null, new LambdaUpdateWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getId, o.getId()).eq(GdGoodsOrder::getVerifyStatus, V_UNUSED)
                .set(GdGoodsOrder::getVerifyStatus, V_USED).set(GdGoodsOrder::getVerifyTime, LocalDateTime.now()).set(GdGoodsOrder::getVerifyBy, operator)
                .set(GdGoodsOrder::getCommissionAmount, commission));
        if (n == 0) throw new BizException("该订单已核销");
        notifyService.send(o.getMemberId(), NotifyService.TYPE_VERIFY, "商品已核销", "【" + o.getGoodsName() + "】已在" + m.getName() + "核销使用", o.getId(), false);
        return orderMapper.selectById(o.getId());
    }

    /** 生成某月结算单（已核销、未结算的订单按商家汇总）；已生成过的商家跳过 */
    @Transactional(rollbackFor = Exception.class)
    public int settle(String period) {
        YearMonth ym = period == null || period.isBlank() ? YearMonth.now().minusMonths(1) : YearMonth.parse(period);
        LocalDateTime from = ym.atDay(1).atStartOfDay(), to = ym.plusMonths(1).atDay(1).atStartOfDay();
        List<GdGoodsOrder> os = orderMapper.selectList(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getVerifyStatus, V_USED).isNull(GdGoodsOrder::getSettleId)
                .ge(GdGoodsOrder::getVerifyTime, from).lt(GdGoodsOrder::getVerifyTime, to));
        int created = 0;
        for (Map.Entry<Long, List<GdGoodsOrder>> e : os.stream().collect(Collectors.groupingBy(GdGoodsOrder::getMerchantId)).entrySet()) {
            boolean exists = settlementMapper.selectCount(new LambdaQueryWrapper<GdSettlement>().eq(GdSettlement::getMerchantId, e.getKey()).eq(GdSettlement::getPeriod, ym.toString())) > 0;
            if (exists) continue;
            BigDecimal gross = BigDecimal.ZERO, comm = BigDecimal.ZERO;
            for (GdGoodsOrder o : e.getValue()) { gross = gross.add(o.getAmount()); comm = comm.add(o.getCommissionAmount() == null ? BigDecimal.ZERO : o.getCommissionAmount()); }
            GdSettlement s = new GdSettlement();
            s.setSettleNo("S" + LocalDateTime.now().format(NO) + String.format("%03d", e.getKey() % 1000));
            s.setMerchantId(e.getKey()); s.setPeriod(ym.toString()); s.setOrderCount(e.getValue().size());
            s.setGrossAmount(gross); s.setCommissionAmount(comm); s.setNetAmount(gross.subtract(comm)); s.setStatus(0);
            settlementMapper.insert(s);
            orderMapper.update(null, new LambdaUpdateWrapper<GdGoodsOrder>().in(GdGoodsOrder::getId, e.getValue().stream().map(GdGoodsOrder::getId).toList()).set(GdGoodsOrder::getSettleId, s.getId()));
            GdMerchant m = merchantMapper.selectById(e.getKey());
            if (m != null && m.getOwnerId() != null) notifyService.send(m.getOwnerId(), NotifyService.TYPE_SYSTEM, "结算单已生成",
                    ym + " 结算单：核销 " + s.getOrderCount() + " 单，总额 ¥" + BalanceService.money(gross) + "，平台抽成 ¥" + BalanceService.money(comm) + "，应结 ¥" + BalanceService.money(s.getNetAmount()), s.getId(), false);
            created++;
        }
        return created;
    }

    @Transactional(rollbackFor = Exception.class)
    public void paySettlement(Long id, String remark) {
        GdSettlement s = settlementMapper.selectById(id);
        if (s == null) throw new BizException("结算单不存在");
        int n = settlementMapper.update(null, new LambdaUpdateWrapper<GdSettlement>().eq(GdSettlement::getId, id).eq(GdSettlement::getStatus, 0)
                .set(GdSettlement::getStatus, 1).set(GdSettlement::getPayTime, LocalDateTime.now()).set(GdSettlement::getPayRemark, remark));
        if (n == 0) throw new BizException("该结算单已打款");
        GdMerchant m = merchantMapper.selectById(s.getMerchantId());
        if (m != null && m.getOwnerId() != null) notifyService.send(m.getOwnerId(), NotifyService.TYPE_SYSTEM, "结算款已打款",
                s.getPeriod() + " 结算款 ¥" + BalanceService.money(s.getNetAmount()) + " 已打款" + (remark == null ? "" : "（" + remark + "）"), id, true);
    }

    /** 商家工作台 */
    public Map<String, Object> workbench(Long memberId) {
        Map<String, Object> r = new LinkedHashMap<>();
        GdMerchant m = mine(memberId);
        r.put("merchant", m);
        if (m == null || m.getStatus() != M_ACTIVE) return r;
        LocalDateTime today = LocalDate.now().atStartOfDay();
        List<GdGoodsOrder> td = orderMapper.selectList(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getMerchantId, m.getId()).eq(GdGoodsOrder::getVerifyStatus, V_USED).ge(GdGoodsOrder::getVerifyTime, today));
        List<GdGoodsOrder> unsettled = orderMapper.selectList(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getMerchantId, m.getId()).eq(GdGoodsOrder::getVerifyStatus, V_USED).isNull(GdGoodsOrder::getSettleId));
        BigDecimal pending = unsettled.stream().map(o -> o.getAmount().subtract(o.getCommissionAmount() == null ? BigDecimal.ZERO : o.getCommissionAmount())).reduce(BigDecimal.ZERO, BigDecimal::add);
        r.put("todayCount", td.size());
        r.put("todayAmount", td.stream().map(GdGoodsOrder::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
        r.put("unsettledAmount", pending);
        r.put("unusedCount", orderMapper.selectCount(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getMerchantId, m.getId()).eq(GdGoodsOrder::getPayStatus, 1).eq(GdGoodsOrder::getVerifyStatus, V_UNUSED)));
        r.put("goods", goodsMapper.selectList(new LambdaQueryWrapper<GdMerchantGoods>().eq(GdMerchantGoods::getMerchantId, m.getId()).orderByAsc(GdMerchantGoods::getSort).orderByDesc(GdMerchantGoods::getId)));
        List<GdGoodsOrder> recent = orderMapper.selectList(new LambdaQueryWrapper<GdGoodsOrder>().eq(GdGoodsOrder::getMerchantId, m.getId()).in(GdGoodsOrder::getPayStatus, 1, 3).orderByDesc(GdGoodsOrder::getId).last("limit 20"));
        nameHelper.members(recent, GdGoodsOrder::getMemberId, GdGoodsOrder::setMemberName);
        r.put("orders", recent);
        r.put("settlements", settlementMapper.selectList(new LambdaQueryWrapper<GdSettlement>().eq(GdSettlement::getMerchantId, m.getId()).orderByDesc(GdSettlement::getPeriod).last("limit 12")));
        return r;
    }

    public Map<String, Object> stats() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("merchants", merchantMapper.selectCount(new LambdaQueryWrapper<GdMerchant>().eq(GdMerchant::getStatus, M_ACTIVE)));
        r.put("pending", merchantMapper.selectCount(new LambdaQueryWrapper<GdMerchant>().eq(GdMerchant::getStatus, M_PENDING)));
        return r;
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }
}
