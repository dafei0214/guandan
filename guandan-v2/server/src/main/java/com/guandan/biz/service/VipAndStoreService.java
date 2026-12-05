package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * v3.2 核心经营服务：
 * 1. 五档平台年费会员（0/199/365/980/1980）+ 2,000 不可提现掼豆抵 1 月掼友卡
 * 2. 最优折不叠加计价引擎（平台会员 vs 211/985 场馆卡 vs 活动折扣，自动取最低单价）
 * 3. 银票预付账本（只读流水 + 原子扣款）
 * 4. 门店现场收银四动作（选桌/开台/续时/点茶加单/结账）
 * 5. 电子发票申请与开票审核
 */
@Service
@RequiredArgsConstructor
public class VipAndStoreService {
    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Pattern EMAIL_RE = Pattern.compile("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$");
    private static final BigDecimal MAX_TEA_PRICE = new BigDecimal("50000.00");
    private static final BigDecimal MAX_INVOICE_AMT = new BigDecimal("500000.00");

    private final GdVipPlanMapper planMapper;
    private final GdMemberVipMapper memberVipMapper;
    private final GdMemberMapper memberMapper;
    private final GdMemberCardMapper memberCardMapper;
    private final GdBaseMapper baseMapper;
    private final GdBaseTableMapper tableMapper;
    private final GdTableSessionMapper sessionMapper;
    private final GdSilverTicketLogMapper silverLogMapper;
    private final GdInvoiceApplyMapper invoiceMapper;
    private final BalanceService balanceService;
    private final BeanService beanService;
    private final PaymentGuard paymentGuard;
    private final PaymentCenterService paymentCenter;
    private final RealAuthComplianceService complianceService;
    private final NotifyService notifyService;
    private final ObjectMapper objectMapper;

    /* ===================== 五档平台会员 ===================== */

    public List<GdVipPlan> listActivePlans() {
        return planMapper.selectList(new LambdaQueryWrapper<GdVipPlan>()
                .eq(GdVipPlan::getStatus, 0).orderByAsc(GdVipPlan::getSort, GdVipPlan::getTierLevel));
    }

    public Map<String, Object> myVipStatus(Long memberId) {
        GdMember m = memberMapper.selectById(memberId);
        if (m == null) throw new BizException("会员不存在");
        GdVipPlan current = resolveActivePlan(m);
        List<GdMemberVip> records = memberVipMapper.selectList(new LambdaQueryWrapper<GdMemberVip>()
                .eq(GdMemberVip::getMemberId, memberId).orderByDesc(GdMemberVip::getId).last("limit 10"));
        long unlimitedCards = memberCardMapper.selectCount(new LambdaQueryWrapper<GdMemberCard>()
                .eq(GdMemberCard::getMemberId, memberId).eq(GdMemberCard::getStatus, 0)
                .eq(GdMemberCard::getUnlimitedFlag, 1).gt(GdMemberCard::getExpireTime, LocalDateTime.now()));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("plan", current);
        out.put("planCode", current != null ? current.getPlanCode() : "FREE");
        out.put("planName", current != null ? current.getPlanName() : "体验卡");
        out.put("expireTime", m.getVipExpireTime());
        out.put("active", m.getVipExpireTime() != null && m.getVipExpireTime().isAfter(LocalDateTime.now()) && !"FREE".equals(m.getVipPlanCode()));
        out.put("silverBalance", m.getSilverBalance() == null ? BigDecimal.ZERO : m.getSilverBalance());
        out.put("balance", m.getBalance() == null ? BigDecimal.ZERO : m.getBalance());
        out.put("beans", m.getBeans() == null ? 0 : m.getBeans());
        out.put("unlimitedCardCount", unlimitedCards);
        out.put("plans", listActivePlans());
        out.put("records", records);
        return out;
    }

    /** 现金/余额开通或续费五档平台会员 */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberVip buyVip(Long memberId, String planCode, int payChannel) {
        String code = planCode == null ? "" : planCode.trim().toUpperCase(Locale.ROOT);
        GdVipPlan plan = planMapper.selectOne(new LambdaQueryWrapper<GdVipPlan>()
                .eq(GdVipPlan::getPlanCode, code).eq(GdVipPlan::getStatus, 0).last("limit 1"));
        if (plan == null) throw new BizException("会员档位不存在或已下架");
        if (plan.getAnnualPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("体验卡注册即自动享有，无需付费开通");
        }
        paymentGuard.assertChannelAllowed(payChannel);
        complianceService.assertCanConsume(memberId, "开通平台" + plan.getPlanName());

        String orderNo = nextNo("VIP");
        BigDecimal amt = plan.getAnnualPrice().setScale(2, RoundingMode.HALF_UP);
        if (payChannel == BalanceService.CH_BALANCE) {
            balanceService.pay(memberId, amt, BalanceService.T_CARD, orderNo, "开通平台" + plan.getPlanName());
        }
        paymentCenter.recordPaid(orderNo, PaymentCenterService.BIZ_CARD, plan.getId(),
                "平台会员·" + plan.getPlanName(), memberId, amt, BigDecimal.ZERO, amt,
                null, payChannel, null, false, true);

        return activateVip(memberId, plan, plan.getValidDays() > 0 ? plan.getValidDays() : 365,
                payChannel == BalanceService.CH_BALANCE ? "BALANCE" : "CASH", amt, 0, orderNo, "付费开通/续费");
    }

    /** BP 表 6：2,000 不可提现掼豆抵扣 1 个月掼友卡 */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberVip renewByBeans(Long memberId, String planCode, int months) {
        int mCnt = Math.min(Math.max(months, 1), 12);
        String code = (planCode == null || planCode.isBlank()) ? "FRIEND" : planCode.trim().toUpperCase(Locale.ROOT);
        GdVipPlan plan = planMapper.selectOne(new LambdaQueryWrapper<GdVipPlan>()
                .eq(GdVipPlan::getPlanCode, code).eq(GdVipPlan::getStatus, 0).last("limit 1"));
        if (plan == null || plan.getBeanRenewMonthly() == null || plan.getBeanRenewMonthly() <= 0) {
            throw new BizException("该会员档位不支持掼豆续费（仅掼友卡支持 2,000 豆/月）");
        }
        complianceService.assertCanConsume(memberId, "掼豆兑换" + plan.getPlanName());
        int needBeans = plan.getBeanRenewMonthly() * mCnt;
        String orderNo = nextNo("VIPB");
        beanService.change(memberId, -needBeans, BeanService.S_EXCHANGE, "VIP_RENEW", plan.getId(),
                "兑换【" + plan.getPlanName() + "】" + mCnt + " 个月");
        return activateVip(memberId, plan, mCnt * 30, "BEAN", BigDecimal.ZERO, needBeans, orderNo,
                "掼豆续费 " + mCnt + " 个月");
    }

    private GdMemberVip activateVip(Long memberId, GdVipPlan plan, int days, String payMode,
                                    BigDecimal payAmt, int beansUsed, String orderNo, String remark) {
        GdMember m = memberMapper.selectById(memberId);
        if (m == null) throw new BizException("会员不存在");
        LocalDateTime now = LocalDateTime.now();
        boolean hasActivePaid = m.getVipPlanCode() != null && !"FREE".equals(m.getVipPlanCode())
                && m.getVipExpireTime() != null && m.getVipExpireTime().isAfter(now);
        if (hasActivePaid && !plan.getPlanCode().equals(m.getVipPlanCode())) {
            GdVipPlan cur = planMapper.selectOne(new LambdaQueryWrapper<GdVipPlan>()
                    .eq(GdVipPlan::getPlanCode, m.getVipPlanCode()).last("limit 1"));
            if (cur != null && nz(cur.getTierLevel(), 0) > nz(plan.getTierLevel(), 0)) {
                throw new BizException("您当前【" + cur.getPlanName() + "】仍在有效期内（至 "
                        + m.getVipExpireTime().toLocalDate() + "），不支持降级为【" + plan.getPlanName() + "】");
            }
        }
        LocalDateTime baseStart = (hasActivePaid && plan.getPlanCode().equals(m.getVipPlanCode()))
                ? m.getVipExpireTime() : now;
        LocalDateTime expire = baseStart.plusDays(days);

        GdMemberVip rec = new GdMemberVip();
        rec.setOrderNo(orderNo);
        rec.setMemberId(memberId);
        rec.setPlanCode(plan.getPlanCode());
        rec.setPlanName(plan.getPlanName());
        rec.setPayMode(payMode);
        rec.setPayAmount(payAmt);
        rec.setBeansUsed(beansUsed);
        rec.setStartTime(now);
        rec.setExpireTime(expire);
        rec.setRemainVouchers(plan.getMonthlyVouchers());
        rec.setRemainLessons(plan.getCoachLessons());
        rec.setStatus(0);
        rec.setRemark(remark);
        memberVipMapper.insert(rec);

        memberMapper.update(null, new LambdaUpdateWrapper<GdMember>()
                .eq(GdMember::getId, memberId)
                .set(GdMember::getVipPlanCode, plan.getPlanCode())
                .set(GdMember::getVipExpireTime, expire));
        notifyService.send(memberId, NotifyService.TYPE_SYSTEM, "平台会员生效通知",
                "您已成功开通【" + plan.getPlanName() + "】，有效期至 " + expire.toLocalDate() + "（与场馆卡叠加按最优折执行）。",
                rec.getId(), false);
        return rec;
    }

    public GdVipPlan resolveActivePlan(GdMember m) {
        if (m == null) return null;
        String code = (m.getVipPlanCode() != null && !m.getVipPlanCode().isBlank()
                && (m.getVipExpireTime() == null || m.getVipExpireTime().isAfter(LocalDateTime.now())))
                ? m.getVipPlanCode() : "FREE";
        GdVipPlan p = planMapper.selectOne(new LambdaQueryWrapper<GdVipPlan>().eq(GdVipPlan::getPlanCode, code).last("limit 1"));
        if (p == null && !"FREE".equals(code)) {
            p = planMapper.selectOne(new LambdaQueryWrapper<GdVipPlan>().eq(GdVipPlan::getPlanCode, "FREE").last("limit 1"));
        }
        return p;
    }

    /* ===================== 最优折不叠加计价引擎（BP §7.4） ===================== */

    public Map<String, Object> calcBestPrice(Long memberId, String sceneRaw, Long baseId, BigDecimal originRaw, Integer promoPct) {
        String scene = sceneRaw == null ? "EVENT" : sceneRaw.trim().toUpperCase(Locale.ROOT);
        BigDecimal origin = (originRaw == null || originRaw.signum() < 0 ? BigDecimal.ZERO : originRaw).setScale(2, RoundingMode.HALF_UP);
        List<Map<String, Object>> candidates = new ArrayList<>();
        candidates.add(Map.of("source", "门市原价", "ratePct", 100, "price", origin));

        if (memberId != null) {
            GdMember m = memberMapper.selectById(memberId);
            GdVipPlan plan = resolveActivePlan(m);
            if (plan != null && !"FREE".equals(plan.getPlanCode())) {
                int pct = switch (scene) {
                    case "EVENT" -> Integer.valueOf(1).equals(plan.getFreeEventFlag()) ? 0 : nz(plan.getEventDiscount(), 100);
                    case "ROOM" -> nz(plan.getRoomDiscount(), 100);
                    case "SHOP" -> nz(plan.getShopDiscount(), 100);
                    default -> 100;
                };
                if (pct < 100) {
                    BigDecimal p = origin.multiply(BigDecimal.valueOf(pct)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    String label = pct == 0 ? ("平台" + plan.getPlanName() + "（免报名）") : ("平台" + plan.getPlanName() + "（" + fmtFold(pct) + "）");
                    candidates.add(Map.of("source", label, "ratePct", pct, "price", p));
                }
            }
            // 指定基地有效 211/985 不限次场馆卡：开放赛台免台费（自带茶）
            if ("HALL".equals(scene) && baseId != null) {
                long hasCard = memberCardMapper.selectCount(new LambdaQueryWrapper<GdMemberCard>()
                        .eq(GdMemberCard::getMemberId, memberId).eq(GdMemberCard::getBaseId, baseId)
                        .eq(GdMemberCard::getStatus, 0).eq(GdMemberCard::getUnlimitedFlag, 1)
                        .gt(GdMemberCard::getExpireTime, LocalDateTime.now()));
                if (hasCard > 0) {
                    candidates.add(Map.of("source", "场馆不限次月/年卡（免台费·自带茶）", "ratePct", 0, "price", BigDecimal.ZERO.setScale(2)));
                }
            }
        }
        if (promoPct != null && promoPct >= 0 && promoPct < 100) {
            BigDecimal p = origin.multiply(BigDecimal.valueOf(promoPct)).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            String label = promoPct == 0 ? "活动特惠（免费）" : ("活动特惠（" + fmtFold(promoPct) + "）");
            candidates.add(Map.of("source", label, "ratePct", promoPct, "price", p));
        }

        Map<String, Object> best = candidates.stream()
                .min(Comparator.comparing(c -> (BigDecimal) c.get("price")))
                .orElse(candidates.get(0));
        BigDecimal finalAmt = (BigDecimal) best.get("price");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("scene", scene);
        out.put("originAmount", origin);
        out.put("finalAmount", finalAmt);
        out.put("savedAmount", origin.subtract(finalAmt).max(BigDecimal.ZERO));
        out.put("appliedSource", best.get("source"));
        out.put("ruleNote", "按商业计划书规则：平台会员、场馆卡与活动折扣可并存，但不重复叠加，系统自动取最优一项");
        out.put("candidates", candidates);
        return out;
    }

    /* ===================== 银票预付账本（BP §6.3） ===================== */

    @Transactional(rollbackFor = Exception.class)
    public BigDecimal rechargeSilver(Long memberId, BigDecimal amountRaw, int payChannel) {
        if (amountRaw == null) throw new BizException("请输入充值金额");
        BigDecimal amt = amountRaw.setScale(2, RoundingMode.HALF_UP);
        if (amt.compareTo(BigDecimal.TEN) < 0 || amt.compareTo(new BigDecimal("20000")) > 0) {
            throw new BizException("单笔银票充值范围 ¥10 ~ ¥20,000");
        }
        paymentGuard.assertChannelAllowed(payChannel);
        complianceService.assertCanConsume(memberId, "银票预付充值");
        String orderNo = nextNo("SLV");
        if (payChannel == BalanceService.CH_BALANCE) {
            balanceService.pay(memberId, amt, BalanceService.T_TABLE, orderNo, "储值转入银票预付");
        }
        paymentCenter.recordPaid(orderNo, PaymentCenterService.BIZ_RECHARGE, 0L,
                "门店银票预付充值", memberId, amt, BigDecimal.ZERO, amt,
                null, payChannel, null, false, false);
        return changeSilver(memberId, amt, "RECHARGE", orderNo, "银票预付充值");
    }

    @Transactional(rollbackFor = Exception.class)
    public BigDecimal changeSilver(Long memberId, BigDecimal deltaRaw, String bizType, String bizNo, String remark) {
        if (deltaRaw == null) throw new BizException("变动金额不能为 0");
        BigDecimal delta = deltaRaw.setScale(2, RoundingMode.HALF_UP);
        if (delta.signum() == 0) throw new BizException("变动金额不能为 0");
        LambdaUpdateWrapper<GdMember> uw = new LambdaUpdateWrapper<GdMember>()
                .eq(GdMember::getId, memberId)
                .setSql("silver_balance = IFNULL(silver_balance,0) + " + delta.toPlainString());
        if (delta.signum() < 0) {
            uw.apply("IFNULL(silver_balance,0) >= {0}", delta.negate());
        }
        if (memberMapper.update(null, uw) == 0) {
            throw new BizException(delta.signum() < 0 ? "银票余额不足" : "会员不存在");
        }
        GdMember m = memberMapper.selectById(memberId);
        BigDecimal after = m.getSilverBalance() == null ? BigDecimal.ZERO : m.getSilverBalance();
        GdSilverTicketLog l = new GdSilverTicketLog();
        l.setMemberId(memberId);
        l.setChangeAmount(delta);
        l.setAfterAmount(after);
        l.setBizType(bizType);
        l.setBizNo(bizNo);
        l.setRemark(remark);
        silverLogMapper.insert(l);
        return after;
    }

    public List<GdSilverTicketLog> silverLogs(Long memberId) {
        return silverLogMapper.selectList(new LambdaQueryWrapper<GdSilverTicketLog>()
                .eq(GdSilverTicketLog::getMemberId, memberId).orderByDesc(GdSilverTicketLog::getId).last("limit 30"));
    }

    /* ===================== 门店实时开台收银（BP §6.3） ===================== */

    public List<Map<String, Object>> baseTableBoard(Long baseId) {
        List<GdBaseTable> tables = tableMapper.selectList(new LambdaQueryWrapper<GdBaseTable>()
                .eq(GdBaseTable::getBaseId, baseId).eq(GdBaseTable::getStatus, 0)
                .orderByAsc(GdBaseTable::getSort, GdBaseTable::getId));
        Map<Long, GdTableSession> activeMap = new HashMap<>();
        for (GdTableSession s : sessionMapper.selectList(new LambdaQueryWrapper<GdTableSession>()
                .eq(GdTableSession::getBaseId, baseId).eq(GdTableSession::getStatus, 0))) {
            activeMap.put(s.getTableId(), s);
        }
        List<Map<String, Object>> out = new ArrayList<>(tables.size());
        for (GdBaseTable t : tables) {
            GdTableSession act = activeMap.get(t.getId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId());
            m.put("tableName", t.getTableName());
            m.put("tableType", t.getTableType());
            m.put("capacity", t.getCapacity());
            m.put("price", t.getPrice());
            m.put("remark", t.getRemark());
            m.put("busy", act != null);
            m.put("activeSessionId", act == null ? null : act.getId());
            m.put("activeSessionNo", act == null ? null : act.getSessionNo());
            out.add(m);
        }
        return out;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdTableSession openSession(Long memberId, Long baseId, Long tableId, int minutes, int players, String lockerNote) {
        if (baseId == null || tableId == null) throw new BizException("请选择基地与桌台");
        GdBase base = baseMapper.selectById(baseId);
        if (base == null || base.getStatus() != 0) throw new BizException("基地不存在或已停业");
        // 行锁锁定桌台记录，避免并发请求同时开台占用同一张赛台/包间
        GdBaseTable table = tableMapper.selectOne(new LambdaQueryWrapper<GdBaseTable>()
                .eq(GdBaseTable::getId, tableId).last("FOR UPDATE"));
        if (table == null || !baseId.equals(table.getBaseId())) throw new BizException("牌桌不属于该基地");
        if (!Integer.valueOf(0).equals(table.getStatus())) throw new BizException("该桌台暂未开放");
        long occupied = sessionMapper.selectCount(new LambdaQueryWrapper<GdTableSession>()
                .eq(GdTableSession::getTableId, tableId).eq(GdTableSession::getStatus, 0));
        if (occupied > 0) throw new BizException("该桌台正在使用中，请选择其他空闲赛台或包间");

        int mins = Math.min(Math.max(minutes <= 0 ? 180 : minutes, 60), 720);
        int pCnt = Math.min(Math.max(players <= 0 ? 4 : players, 1), 16);
        boolean isRoom = Integer.valueOf(2).equals(table.getTableType());
        String zone = isRoom ? "ROOM" : (table.getTableName() != null && table.getTableName().contains("会员") ? "VIP_ZONE" : "HALL");
        BigDecimal unitRate = table.getPrice() == null ? new BigDecimal("60.00") : table.getPrice();
        // 以 3 小时为标准基准价，超出按小时比例计价
        BigDecimal rawTableAmt = unitRate.multiply(BigDecimal.valueOf(mins))
                .divide(BigDecimal.valueOf(180), 2, RoundingMode.HALF_UP);

        GdTableSession s = new GdTableSession();
        s.setSessionNo(nextNo("TS"));
        s.setBaseId(baseId);
        s.setTableId(tableId);
        s.setTableName(table.getTableName());
        s.setMemberId(memberId);
        s.setSceneZone(zone);
        s.setPlayerCount(pCnt);
        s.setHourlyRate(unitRate);
        s.setBookedMinutes(mins);
        s.setStartTime(LocalDateTime.now());
        s.setTableAmount(rawTableAmt);
        s.setTeaAmount(BigDecimal.ZERO);
        s.setTeaItemsJson("[]");
        s.setLockerNote(lockerNote == null ? null : lockerNote.trim());
        s.setStatus(0);
        recalcSessionPrice(s);
        sessionMapper.insert(s);
        return s;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdTableSession extendSession(Long sessionId, int addMinutes, Long uid, boolean isAdmin) {
        GdTableSession s = requireActiveSession(sessionId, uid, isAdmin);
        int add = Math.min(Math.max(addMinutes, 30), 360);
        int newMins = s.getBookedMinutes() + add;
        s.setBookedMinutes(newMins);
        s.setTableAmount(s.getHourlyRate().multiply(BigDecimal.valueOf(newMins))
                .divide(BigDecimal.valueOf(180), 2, RoundingMode.HALF_UP));
        recalcSessionPrice(s);
        sessionMapper.updateById(s);
        return s;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdTableSession addTeaItems(Long sessionId, List<Map<String, Object>> newItems, Long uid, boolean isAdmin) {
        GdTableSession s = requireActiveSession(sessionId, uid, isAdmin);
        if (newItems == null || newItems.isEmpty()) throw new BizException("请选择要加单的茶水或茶点");
        if (newItems.size() > 30) throw new BizException("单次最多加单 30 项");
        List<Map<String, Object>> all = new ArrayList<>();
        try {
            if (s.getTeaItemsJson() != null && !s.getTeaItemsJson().isBlank()) {
                all.addAll(objectMapper.readValue(s.getTeaItemsJson(), new TypeReference<>() {}));
            }
        } catch (Exception ignored) {}
        if (all.size() + newItems.size() > 100) throw new BizException("单桌茶水加单明细不能超过 100 项");
        for (Map<String, Object> it : newItems) {
            if (it == null) throw new BizException("加单明细不能为空");
            String name = String.valueOf(it.getOrDefault("name", "")).trim();
            if (name.isEmpty()) name = "功夫茶";
            if (name.length() > 60) name = name.substring(0, 60);
            BigDecimal price;
            int qty;
            try {
                price = new BigDecimal(String.valueOf(it.getOrDefault("price", "0")).trim()).setScale(2, RoundingMode.HALF_UP);
                qty = Integer.parseInt(String.valueOf(it.getOrDefault("qty", "1")).trim());
            } catch (NumberFormatException ex) {
                throw new BizException("茶水单价或数量格式不正确");
            }
            if (price.signum() <= 0 || price.compareTo(MAX_TEA_PRICE) > 0) {
                throw new BizException("商品单价须在 ¥0.01 ~ ¥50,000 之间");
            }
            qty = Math.min(Math.max(qty, 1), 20);
            all.add(Map.of("name", name, "price", price, "qty", qty));
        }
        BigDecimal teaSum = BigDecimal.ZERO;
        for (Map<String, Object> it : all) {
            BigDecimal p = new BigDecimal(String.valueOf(it.get("price")));
            int q = Integer.parseInt(String.valueOf(it.get("qty")));
            teaSum = teaSum.add(p.multiply(BigDecimal.valueOf(q)));
        }
        try { s.setTeaItemsJson(objectMapper.writeValueAsString(all)); } catch (Exception ignored) {}
        s.setTeaAmount(teaSum.setScale(2, RoundingMode.HALF_UP));
        recalcSessionPrice(s);
        sessionMapper.updateById(s);
        return s;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdTableSession settleSession(Long sessionId, String payMethodRaw, Long uid, boolean isAdmin) {
        GdTableSession s = requireActiveSession(sessionId, uid, isAdmin);
        recalcSessionPrice(s);
        String pm = (payMethodRaw == null || payMethodRaw.isBlank()) ? "BALANCE" : payMethodRaw.trim().toUpperCase(Locale.ROOT);
        BigDecimal pay = s.getPayAmount();
        if (pay.signum() > 0) {
            complianceService.assertCanConsume(s.getMemberId(), "门店开台结账 " + s.getTableName());
            switch (pm) {
                case "SILVER" -> {
                    changeSilver(s.getMemberId(), pay.negate(), "SESSION_PAY", s.getSessionNo(), "门店开台结账：" + s.getTableName());
                    paymentCenter.recordPaid(s.getSessionNo(), PaymentCenterService.BIZ_TABLE_FEE, s.getId(),
                            "门店开台·" + s.getTableName(), s.getMemberId(),
                            s.getTableAmount().add(s.getTeaAmount()), s.getDiscountAmount(), pay,
                            null, BalanceService.CH_BALANCE, "SLV-" + s.getSessionNo(), false, true);
                }
                case "BALANCE" -> {
                    balanceService.pay(s.getMemberId(), pay, BalanceService.T_TABLE, s.getSessionNo(), "门店开台结账：" + s.getTableName());
                    paymentCenter.recordPaid(s.getSessionNo(), PaymentCenterService.BIZ_TABLE_FEE, s.getId(),
                            "门店开台·" + s.getTableName(), s.getMemberId(),
                            s.getTableAmount().add(s.getTeaAmount()), s.getDiscountAmount(), pay,
                            null, BalanceService.CH_BALANCE, null, false, true);
                }
                case "MOCK_WX" -> {
                    paymentGuard.assertMockEnabled();
                    paymentCenter.recordPaid(s.getSessionNo(), PaymentCenterService.BIZ_TABLE_FEE, s.getId(),
                            "门店开台·" + s.getTableName(), s.getMemberId(),
                            s.getTableAmount().add(s.getTeaAmount()), s.getDiscountAmount(), pay,
                            null, BalanceService.CH_MOCK, null, false, true);
                }
                default -> throw new BizException("不支持的结算方式：" + pm);
            }
        } else {
            pm = "CARD_FREE";
        }
        int updated = sessionMapper.update(null, new LambdaUpdateWrapper<GdTableSession>()
                .eq(GdTableSession::getId, s.getId()).eq(GdTableSession::getStatus, 0)
                .set(GdTableSession::getStatus, 1)
                .set(GdTableSession::getPayMethod, pm)
                .set(GdTableSession::getEndTime, LocalDateTime.now())
                .set(GdTableSession::getDiscountAmount, s.getDiscountAmount())
                .set(GdTableSession::getDiscountSource, s.getDiscountSource())
                .set(GdTableSession::getPayAmount, pay));
        if (updated == 0) throw new BizException("该开台单已结账或取消");
        return sessionMapper.selectById(s.getId());
    }

    /** 取消误开的空台单（仅限进行中且尚未产生茶水加单，管理员可强制取消） */
    @Transactional(rollbackFor = Exception.class)
    public GdTableSession cancelSession(Long sessionId, Long uid, boolean isAdmin) {
        GdTableSession s = requireActiveSession(sessionId, uid, isAdmin);
        if (!isAdmin && s.getTeaAmount() != null && s.getTeaAmount().signum() > 0) {
            throw new BizException("该桌台已有茶水加单，无法自助取消，请联系门店前台处理");
        }
        int updated = sessionMapper.update(null, new LambdaUpdateWrapper<GdTableSession>()
                .eq(GdTableSession::getId, s.getId()).eq(GdTableSession::getStatus, 0)
                .set(GdTableSession::getStatus, 2)
                .set(GdTableSession::getEndTime, LocalDateTime.now())
                .set(GdTableSession::getPayAmount, BigDecimal.ZERO)
                .set(GdTableSession::getRemark, isAdmin ? "门店前台取消开台" : "会员自助取消空台"));
        if (updated == 0) throw new BizException("该开台单已结账或取消");
        return sessionMapper.selectById(s.getId());
    }

    public List<GdTableSession> mySessions(Long memberId) {
        return sessionMapper.selectList(new LambdaQueryWrapper<GdTableSession>()
                .eq(GdTableSession::getMemberId, memberId).orderByDesc(GdTableSession::getId).last("limit 20"));
    }

    private GdTableSession requireActiveSession(Long id, Long uid, boolean isAdmin) {
        GdTableSession s = sessionMapper.selectById(id);
        if (s == null) throw new BizException("开台记录不存在");
        if (!isAdmin && !s.getMemberId().equals(uid)) throw new BizException(403, "无权操作他人开台单");
        if (!Integer.valueOf(0).equals(s.getStatus())) throw new BizException("该开台单已结束");
        return s;
    }

    private void recalcSessionPrice(GdTableSession s) {
        String scene = "ROOM".equals(s.getSceneZone()) ? "ROOM" : "HALL";
        Map<String, Object> best = calcBestPrice(s.getMemberId(), scene, s.getBaseId(), s.getTableAmount(), null);
        BigDecimal bestTable = (BigDecimal) best.get("finalAmount");
        BigDecimal saved = (BigDecimal) best.get("savedAmount");
        s.setDiscountAmount(saved);
        s.setDiscountSource(String.valueOf(best.get("appliedSource")));
        s.setPayAmount(bestTable.add(s.getTeaAmount() == null ? BigDecimal.ZERO : s.getTeaAmount()).setScale(2, RoundingMode.HALF_UP));
    }

    /* ===================== 电子发票申请 ===================== */

    @Transactional(rollbackFor = Exception.class)
    public GdInvoiceApply applyInvoice(Long memberId, GdInvoiceApply in) {
        if (in == null) throw new BizException("请填写开票信息");
        int titleType = in.getTitleType() == null ? 1 : in.getTitleType();
        if (titleType != 1 && titleType != 2) throw new BizException("抬头类型仅支持个人(1)或企业/单位(2)");
        if (in.getInvoiceTitle() == null || in.getInvoiceTitle().isBlank()) throw new BizException("请填写发票抬头");
        String title = in.getInvoiceTitle().trim();
        if (title.length() > 120) throw new BizException("发票抬头不能超过 120 字");
        String taxNo = in.getTaxNo() == null ? null : in.getTaxNo().trim().toUpperCase(Locale.ROOT);
        if (titleType == 2 && (taxNo == null || taxNo.length() < 15 || taxNo.length() > 20)) {
            throw new BizException("企业/社会组织抬头请填写 15~20 位纳税人识别号");
        }
        String email = in.getEmail() == null ? "" : in.getEmail().trim();
        if (!EMAIL_RE.matcher(email).matches()) throw new BizException("请填写有效的接收邮箱");
        if (in.getAmount() == null) throw new BizException("开票金额必须大于 0");
        BigDecimal amt = in.getAmount().setScale(2, RoundingMode.HALF_UP);
        if (amt.signum() <= 0 || amt.compareTo(MAX_INVOICE_AMT) > 0) {
            throw new BizException("单次开票金额须在 ¥0.01 ~ ¥500,000 之间");
        }
        String orderNos = in.getOrderNos() == null ? null : in.getOrderNos().trim();
        if (orderNos != null && !orderNos.isEmpty()) {
            Set<String> reqNos = parseOrderNos(orderNos);
            if (!reqNos.isEmpty()) {
                List<GdInvoiceApply> existing = invoiceMapper.selectList(new LambdaQueryWrapper<GdInvoiceApply>()
                        .eq(GdInvoiceApply::getMemberId, memberId).in(GdInvoiceApply::getStatus, 0, 1)
                        .isNotNull(GdInvoiceApply::getOrderNos));
                for (GdInvoiceApply old : existing) {
                    for (String oldNo : parseOrderNos(old.getOrderNos())) {
                        if (reqNos.contains(oldNo)) {
                            throw new BizException("订单 " + oldNo + " 已提交或已开具电子发票，请勿重复开票");
                        }
                    }
                }
            }
            orderNos = String.join(",", reqNos);
            if (orderNos.length() > 480) throw new BizException("关联单号过长，请分批申请");
        }
        GdInvoiceApply e = new GdInvoiceApply();
        e.setApplyNo(nextNo("INV"));
        e.setMemberId(memberId);
        e.setTitleType(titleType);
        e.setInvoiceTitle(title);
        e.setTaxNo(titleType == 2 ? taxNo : null);
        e.setEmail(email);
        e.setOrderNos(orderNos == null || orderNos.isEmpty() ? null : orderNos);
        e.setAmount(amt);
        e.setCategoryName(in.getCategoryName() == null || in.getCategoryName().isBlank() ? "体育赛事/场地服务费" : in.getCategoryName().trim());
        e.setStatus(0);
        invoiceMapper.insert(e);
        return e;
    }

    private static Set<String> parseOrderNos(String raw) {
        Set<String> out = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) return out;
        for (String p : raw.split("[,，;；\\s]+")) {
            String s = p.trim();
            if (!s.isEmpty()) out.add(s);
        }
        return out;
    }

    public List<GdInvoiceApply> myInvoices(Long memberId) {
        return invoiceMapper.selectList(new LambdaQueryWrapper<GdInvoiceApply>()
                .eq(GdInvoiceApply::getMemberId, memberId).orderByDesc(GdInvoiceApply::getId).last("limit 30"));
    }

    @Transactional(rollbackFor = Exception.class)
    public GdInvoiceApply auditInvoice(Long id, boolean approve, String invoiceNo, String invoiceUrl, String remark, String operator) {
        GdInvoiceApply e = invoiceMapper.selectById(id);
        if (e == null) throw new BizException("开票申请不存在");
        int updated = invoiceMapper.update(null, new LambdaUpdateWrapper<GdInvoiceApply>()
                .eq(GdInvoiceApply::getId, id).eq(GdInvoiceApply::getStatus, 0)
                .set(GdInvoiceApply::getStatus, approve ? 1 : 2)
                .set(GdInvoiceApply::getInvoiceNo, approve ? (invoiceNo == null || invoiceNo.isBlank() ? "DZ" + System.currentTimeMillis() : invoiceNo.trim()) : null)
                .set(GdInvoiceApply::getInvoiceUrl, invoiceUrl)
                .set(GdInvoiceApply::getAuditBy, operator)
                .set(GdInvoiceApply::getAuditTime, LocalDateTime.now())
                .set(GdInvoiceApply::getAuditRemark, remark));
        if (updated == 0) throw new BizException("该开票申请已处理");
        GdInvoiceApply after = invoiceMapper.selectById(id);
        notifyService.send(e.getMemberId(), NotifyService.TYPE_SYSTEM,
                approve ? "电子发票已开具" : "电子发票申请已驳回",
                approve ? ("发票号：" + after.getInvoiceNo() + "，已发送至 " + e.getEmail()) : ("驳回原因：" + (remark == null ? "-" : remark)),
                e.getId(), false);
        return after;
    }

    private static int nz(Integer v, int def) { return v == null ? def : v; }
    private static String nextNo(String prefix) {
        return prefix + LocalDateTime.now().format(NO_FMT) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
    private static String fmtFold(int pct) {
        return (pct % 10 == 0) ? ((pct / 10) + "折") : ((pct / 10.0) + "折");
    }
}
