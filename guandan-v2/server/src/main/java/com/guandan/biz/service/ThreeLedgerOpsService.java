package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.event.OrderPaidEvent;
import com.guandan.biz.event.OrderRefundedEvent;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * v3.2 三套账风控与经营治理服务（对齐 BP §8.2 / §7.5 / §15）：
 * 1. 赛事报名费 25%×4 订单级四向自动分账 + 前 30% 奖池梯度试算 + 审资分离
 * 2. 每日凌晨三套账自动对账（差异 > 0.1% 自动标红告警）+ 月结三表（收入/分账/预收备付）
 * 3. 后台首屏固定 8 数 KPI
 * 4. 门店 4 项月度考核（连 2 月督导 / 连 3 月暂停导流）
 * 5. 约局未成局自动取消+邻近局推荐 & 赛后 24h 复盘推送
 * 6. 投诉 24h 首次响应 SLA & 封号 7 日申诉闭环
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ThreeLedgerOpsService {
    private static final DateTimeFormatter NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Set<String> VALID_RULING_ACTIONS = Set.of("WARN", "REFUND", "UNBAN", "DEDUCT_CREDIT", "BAN", "REJECT");

    private final GdEventSplitLedgerMapper splitMapper;
    private final GdDailyReconcileMapper reconcileMapper;
    private final GdStoreAssessmentMapper assessMapper;
    private final GdComplaintMapper complaintMapper;
    private final GdBaseMapper baseMapper;
    private final GdMatchMapper matchMapper;
    private final GdMatchMemberMapper matchMemberMapper;
    private final GdMemberMapper memberMapper;
    private final ConfigService configService;
    private final NotifyService notifyService;
    private final JdbcTemplate jdbc;

    /* ===================== 审改/审资分离硬约束（BP §15.2） ===================== */

    public void assertSegregation(String prevOperator, String currentOperator, String actionDesc) {
        if (prevOperator == null || prevOperator.isBlank() || currentOperator == null || currentOperator.isBlank()) return;
        if (!prevOperator.equalsIgnoreCase(currentOperator)) return;
        boolean strict = configService.getBool("gd.sod.strict", false);
        if (strict || !"admin".equalsIgnoreCase(currentOperator)) {
            throw new BizException(403, "违反审改/审资分离原则：同一账号（" + currentOperator + "）不可连续执行「" + actionDesc + "」");
        }
    }

    /* ===================== 赛事报名费 25%×4 四向自动分账（BP §8.2） ===================== */

    @EventListener
    public void onOrderPaid(OrderPaidEvent ev) {
        if (ev == null || ev.getBizType() != PaymentCenterService.BIZ_EVENT) return;
        if (ev.getPayAmount() == null || ev.getPayAmount().signum() <= 0) return;
        try {
            recordEventSplit(ev.getOrderNo(), ev.getBizId(), ev.getBizTitle(), ev.getMemberId(), ev.getPayAmount(), "支付事件自动四向等分");
        } catch (Exception ex) {
            log.warn("auto event split failed orderNo={}: {}", ev.getOrderNo(), ex.getMessage());
        }
    }

    @EventListener
    public void onOrderRefunded(OrderRefundedEvent ev) {
        if (ev == null || ev.getOrderNo() == null) return;
        splitMapper.update(null, new LambdaUpdateWrapper<GdEventSplitLedger>()
                .eq(GdEventSplitLedger::getOrderNo, ev.getOrderNo())
                .eq(GdEventSplitLedger::getStatus, 0)
                .set(GdEventSplitLedger::getStatus, 1)
                .set(GdEventSplitLedger::getRemark, "订单已退款，四向分账同步冲销"));
    }

    /** 幂等写入单笔赛事报名费 25%×4 四向分账（尾差归赛事运营，分毫不差） */
    @Transactional(rollbackFor = Exception.class)
    public GdEventSplitLedger recordEventSplit(String orderNo, Long eventId, String eventName,
                                               Long memberId, BigDecimal grossRaw, String remark) {
        GdEventSplitLedger exist = splitMapper.selectOne(new LambdaQueryWrapper<GdEventSplitLedger>()
                .eq(GdEventSplitLedger::getOrderNo, orderNo).last("limit 1"));
        if (exist != null) return exist;

        BigDecimal gross = grossRaw.setScale(2, RoundingMode.HALF_UP);
        BigDecimal q = gross.multiply(new BigDecimal("0.25")).setScale(2, RoundingMode.DOWN);
        BigDecimal ops = gross.subtract(q.multiply(BigDecimal.valueOf(3)));
        int beanRate = (int) configService.getLong("gd.bean.rate", 10);

        GdEventSplitLedger l = new GdEventSplitLedger();
        l.setOrderNo(orderNo);
        l.setEventId(eventId == null ? 0L : eventId);
        l.setEventName(eventName == null ? "赛事报名" : eventName);
        l.setMemberId(memberId == null ? 0L : memberId);
        l.setGrossAmount(gross);
        l.setGrossBeans(gross.multiply(BigDecimal.valueOf(beanRate)).intValue());
        l.setPoolAmount(q);
        l.setChannelAmount(q);
        l.setPlatformAmount(q);
        l.setOpsAmount(ops);
        l.setPoolSettled(0);
        l.setStatus(0);
        l.setRemark(remark);
        splitMapper.insert(l);
        return l;
    }

    /** 前 30% 名次奖池分配试算（BP 表 7） */
    public Map<String, Object> previewPrizePool(Long eventId, Integer overridePlayers) {
        List<GdEventSplitLedger> rows = splitMapper.selectList(new LambdaQueryWrapper<GdEventSplitLedger>()
                .eq(eventId != null && eventId > 0, GdEventSplitLedger::getEventId, eventId)
                .eq(GdEventSplitLedger::getStatus, 0));
        BigDecimal gross = sum(rows, GdEventSplitLedger::getGrossAmount);
        BigDecimal pool = sum(rows, GdEventSplitLedger::getPoolAmount);
        BigDecimal channel = sum(rows, GdEventSplitLedger::getChannelAmount);
        BigDecimal platform = sum(rows, GdEventSplitLedger::getPlatformAmount);
        BigDecimal ops = sum(rows, GdEventSplitLedger::getOpsAmount);

        int players = overridePlayers != null && overridePlayers > 0 ? overridePlayers : Math.max(rows.size(), 1);
        int winners = Math.max(1, (int) Math.ceil(players * 0.30));
        int beanRate = (int) configService.getLong("gd.bean.rate", 10);

        // 按递减权重 (winners - rank + 1) 分配名次奖池
        double totalWeight = winners * (winners + 1) / 2.0;
        List<Map<String, Object>> tiers = new ArrayList<>();
        BigDecimal assigned = BigDecimal.ZERO;
        for (int rank = 1; rank <= winners; rank++) {
            double w = (winners - rank + 1) / totalWeight;
            BigDecimal amt = (rank == winners)
                    ? pool.subtract(assigned).max(BigDecimal.ZERO)
                    : pool.multiply(BigDecimal.valueOf(w)).setScale(2, RoundingMode.HALF_UP);
            assigned = assigned.add(amt);
            tiers.add(Map.of(
                    "rank", rank,
                    "ratioPct", Math.round(w * 1000.0) / 10.0,
                    "amount", amt,
                    "beans", amt.multiply(BigDecimal.valueOf(beanRate)).intValue()
            ));
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("eventId", eventId);
        out.put("orderCount", rows.size());
        out.put("playerCount", players);
        out.put("winnerCount", winners);
        out.put("grossAmount", gross);
        out.put("poolAmount", pool);
        out.put("channelAmount", channel);
        out.put("platformAmount", platform);
        out.put("opsAmount", ops);
        out.put("beanRate", beanRate);
        out.put("tiers", tiers);
        out.put("complianceNote", "奖池以不可提现掼豆/奖品形式发放，赛后 3 个工作日内完成复核");
        return out;
    }

    /** 标记赛事奖池已核发（带审资分离检查） */
    @Transactional(rollbackFor = Exception.class)
    public int settleEventPool(Long eventId, String operator) {
        List<GdEventSplitLedger> pending = splitMapper.selectList(new LambdaQueryWrapper<GdEventSplitLedger>()
                .eq(GdEventSplitLedger::getEventId, eventId).eq(GdEventSplitLedger::getStatus, 0)
                .eq(GdEventSplitLedger::getPoolSettled, 0));
        if (pending.isEmpty()) throw new BizException("该赛事暂无待核发的奖池记录");
        for (GdEventSplitLedger l : pending) {
            assertSegregation(l.getCreateBy(), operator, "赛事奖池发放");
        }
        return splitMapper.update(null, new LambdaUpdateWrapper<GdEventSplitLedger>()
                .eq(GdEventSplitLedger::getEventId, eventId).eq(GdEventSplitLedger::getStatus, 0)
                .eq(GdEventSplitLedger::getPoolSettled, 0)
                .set(GdEventSplitLedger::getPoolSettled, 1)
                .set(GdEventSplitLedger::getSettledBy, operator)
                .set(GdEventSplitLedger::getSettledTime, LocalDateTime.now()));
    }

    /** 掼豆 10:1 现金补差试算（BP §8.1） */
    public Map<String, Object> beanMixCalc(BigDecimal feeAmount, int availableBeans) {
        int rate = (int) configService.getLong("gd.bean.rate", 10);
        BigDecimal fee = (feeAmount == null ? new BigDecimal("20.00") : feeAmount).setScale(2, RoundingMode.HALF_UP);
        int maxBeansNeeded = fee.multiply(BigDecimal.valueOf(rate)).intValue();
        int useBeans = Math.max(0, Math.min(availableBeans, maxBeansNeeded));
        BigDecimal beanDeduction = BigDecimal.valueOf(useBeans).divide(BigDecimal.valueOf(rate), 2, RoundingMode.DOWN);
        BigDecimal cashTopUp = fee.subtract(beanDeduction).max(BigDecimal.ZERO);
        return Map.of("feeAmount", fee, "beanRate", rate, "maxBeansNeeded", maxBeansNeeded,
                "useBeans", useBeans, "beanDeduction", beanDeduction, "cashTopUp", cashTopUp);
    }

    /* ===================== 三套账每日对账 + 月结三表（BP §15.5） ===================== */

    /** 由 JobManager (sys_job: gdTask.dailyReconcile()) 每日 02:05 统一调度 */
    public GdDailyReconcile runYesterdayReconcile(String operator) {
        return runDailyReconcile(LocalDate.now().minusDays(1).toString(), operator);
    }

    /** 人工核销对账异常（带审资分离检查，并追加核销说明以保留原始差异审计痕迹） */
    @Transactional(rollbackFor = Exception.class)
    public GdDailyReconcile checkDailyReconcile(Long id, String noteRaw, String operator) {
        GdDailyReconcile rec = reconcileMapper.selectById(id);
        if (rec == null) throw new BizException("对账记录不存在");
        if (!Integer.valueOf(1).equals(rec.getStatus())) {
            throw new BizException("仅差异告警（异常）状态的对账单需要人工核销");
        }
        assertSegregation(rec.getCreateBy(), operator, "人工核销对账差异");
        String note = (noteRaw == null || noteRaw.isBlank()) ? "人工复核一致" : noteRaw.trim();
        String origin = rec.getAlertMsg() == null ? "" : rec.getAlertMsg();
        String merged = origin.isBlank() ? ("【核销】" + note) : (origin + " ｜ 【核销】" + note);
        if (merged.length() > 480) merged = merged.substring(0, 480);
        int updated = reconcileMapper.update(null, new LambdaUpdateWrapper<GdDailyReconcile>()
                .eq(GdDailyReconcile::getId, id).eq(GdDailyReconcile::getStatus, 1)
                .set(GdDailyReconcile::getStatus, 2)
                .set(GdDailyReconcile::getAlertMsg, merged)
                .set(GdDailyReconcile::getCheckedBy, operator)
                .set(GdDailyReconcile::getCheckedTime, LocalDateTime.now()));
        if (updated == 0) throw new BizException("该对账记录已被核销");
        return reconcileMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public GdDailyReconcile runDailyReconcile(String bizDateRaw, String operator) {
        LocalDate d = parseDate(bizDateRaw);
        LocalDateTime start = d.atStartOfDay();
        LocalDateTime end = d.plusDays(1).atStartOfDay();

        Map<String, Object> payStat = jdbc.queryForMap(
                "SELECT COUNT(*) cnt, IFNULL(SUM(fee_amount - IFNULL(discount_amount,0)),0) gross_amt, IFNULL(SUM(pay_amount),0) net_amt " +
                "FROM gd_payment_order WHERE pay_status IN (1,3) AND pay_time >= ? AND pay_time < ?", start, end);
        BigDecimal refundAmt = bd(jdbc.queryForObject(
                "SELECT IFNULL(SUM(pay_amount),0) FROM gd_payment_order WHERE pay_status = 3 AND refund_time >= ? AND refund_time < ?",
                BigDecimal.class, start, end));
        BigDecimal payBalChannel = bd(jdbc.queryForObject(
                "SELECT IFNULL(SUM(pay_amount),0) FROM gd_payment_order WHERE pay_status IN (1,3) AND pay_channel = 4 AND pay_time >= ? AND pay_time < ?",
                BigDecimal.class, start, end));
        BigDecimal balLogOut = bd(jdbc.queryForObject(
                "SELECT IFNULL(SUM(ABS(change_amount)),0) FROM gd_balance_log WHERE change_amount < 0 AND create_time >= ? AND create_time < ?",
                BigDecimal.class, start, end));
        BigDecimal silverLogOut = bd(jdbc.queryForObject(
                "SELECT IFNULL(SUM(ABS(change_amount)),0) FROM gd_silver_ticket_log WHERE change_amount < 0 AND create_time >= ? AND create_time < ?",
                BigDecimal.class, start, end));
        BigDecimal splitSum = bd(jdbc.queryForObject(
                "SELECT IFNULL(SUM(pool_amount + channel_amount + platform_amount + ops_amount),0) FROM gd_event_split_ledger WHERE status = 0 AND create_time >= ? AND create_time < ?",
                BigDecimal.class, start, end));

        int beanRate = Math.max(1, (int) configService.getLong("gd.bean.rate", 10));
        Map<String, Object> pre = jdbc.queryForMap(
                "SELECT IFNULL(SUM(balance),0) bal, IFNULL(SUM(silver_balance),0) slv, IFNULL(SUM(beans),0) beans FROM gd_member");
        BigDecimal prepaid = bd(pre.get("bal")).add(bd(pre.get("slv")))
                .add(bd(pre.get("beans")).divide(BigDecimal.valueOf(beanRate), 2, RoundingMode.HALF_UP));

        BigDecimal orderGross = bd(payStat.get("gross_amt"));
        BigDecimal payNet = bd(payStat.get("net_amt"));
        BigDecimal walletOut = balLogOut.add(silverLogOut);
        BigDecimal diff1 = orderGross.subtract(payNet).abs();
        BigDecimal diff2 = payBalChannel.subtract(walletOut).abs();
        BigDecimal maxDiff = diff1.max(diff2);

        BigDecimal baseDenom = payNet.max(walletOut);
        BigDecimal diffPct = baseDenom.signum() == 0 ? BigDecimal.ZERO
                : maxDiff.multiply(BigDecimal.valueOf(100)).divide(baseDenom, 4, RoundingMode.HALF_UP);
        BigDecimal threshold = new BigDecimal(configService.get("gd.reconcile.alertPct", "0.1"));
        boolean alert = diffPct.compareTo(threshold) > 0;

        GdDailyReconcile rec = reconcileMapper.selectOne(new LambdaQueryWrapper<GdDailyReconcile>()
                .eq(GdDailyReconcile::getBizDate, d.toString()).last("limit 1"));
        if (rec == null) rec = new GdDailyReconcile();
        rec.setBizDate(d.toString());
        rec.setOrderCount(((Number) payStat.get("cnt")).intValue());
        rec.setOrderGrossAmount(orderGross);
        rec.setPayNetAmount(payNet);
        rec.setWalletPayAmount(walletOut);
        rec.setRefundAmount(refundAmt);
        rec.setSplitTotalAmount(splitSum);
        rec.setPrepaidBalance(prepaid);
        rec.setDiffAmount(maxDiff);
        rec.setDiffRatePct(diffPct);
        rec.setStatus(alert ? 1 : 0);
        rec.setAlertMsg(alert
                ? String.format("差异率 %.4f%% 超过阈值 %s%%（订单-支付差 ¥%s，余额渠道-流水差 ¥%s）", diffPct, threshold, diff1, diff2)
                : "三方流水核对一致");
        rec.setUpdateBy(operator);
        if (rec.getId() == null) {
            rec.setCreateBy(operator);
            reconcileMapper.insert(rec);
        } else {
            reconcileMapper.updateById(rec);
        }
        return rec;
    }

    /** 月结三表（收入表 / 分账表 / 预收款专户备付表） */
    public Map<String, Object> monthlyThreeReports(String periodRaw) {
        YearMonth ym = parsePeriod(periodRaw);
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.plusMonths(1).atDay(1).atStartOfDay();

        List<Map<String, Object>> incomeLines = jdbc.queryForList(
                "SELECT biz_type, COUNT(*) orders, IFNULL(SUM(CASE WHEN pay_status=1 THEN pay_amount ELSE 0 END),0) net_income, " +
                "IFNULL(SUM(CASE WHEN pay_status=3 THEN pay_amount ELSE 0 END),0) refunded " +
                "FROM gd_payment_order WHERE pay_time >= ? AND pay_time < ? GROUP BY biz_type ORDER BY biz_type", start, end);
        Map<Integer, String> bizNames = Map.of(1,"赛事报名",2,"商家商品",3,"会员/场馆卡",4,"陪打预约",5,"自营商城",6,"牌桌/开台",7,"储值/银票预收");
        BigDecimal totalRevenue = BigDecimal.ZERO;
        for (Map<String, Object> row : incomeLines) {
            int bt = ((Number) row.get("biz_type")).intValue();
            row.put("bizName", bizNames.getOrDefault(bt, "其他"));
            if (bt != 7) totalRevenue = totalRevenue.add(bd(row.get("net_income"))); // 充值属于预收款，不确认收入！
        }

        Map<String, Object> splitRow = jdbc.queryForMap(
                "SELECT IFNULL(SUM(gross_amount),0) gross, IFNULL(SUM(pool_amount),0) pool, " +
                "IFNULL(SUM(channel_amount),0) channel, IFNULL(SUM(platform_amount),0) platform, IFNULL(SUM(ops_amount),0) ops " +
                "FROM gd_event_split_ledger WHERE status = 0 AND create_time >= ? AND create_time < ?", start, end);
        BigDecimal outSplit = bd(splitRow.get("pool")).add(bd(splitRow.get("channel"))).add(bd(splitRow.get("ops")));

        int beanRate = Math.max(1, (int) configService.getLong("gd.bean.rate", 10));
        Map<String, Object> pre = jdbc.queryForMap(
                "SELECT IFNULL(SUM(balance),0) balanceSum, IFNULL(SUM(silver_balance),0) silverSum, IFNULL(SUM(beans),0) beanSum FROM gd_member");
        BigDecimal beanYuan = bd(pre.get("beanSum")).divide(BigDecimal.valueOf(beanRate), 2, RoundingMode.HALF_UP);
        BigDecimal totalPrepaid = bd(pre.get("balanceSum")).add(bd(pre.get("silverSum"))).add(beanYuan);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("period", ym.toString());
        out.put("incomeTable", incomeLines);
        out.put("recognizedRevenue", totalRevenue);
        out.put("splitTable", splitRow);
        out.put("outSplitAmount", outSplit);
        out.put("platformRetained", totalRevenue.subtract(outSplit));
        out.put("prepaidTable", Map.of(
                "memberBalance", bd(pre.get("balanceSum")),
                "silverTicket", bd(pre.get("silverSum")),
                "beansCount", ((Number) pre.get("beanSum")).longValue(),
                "beansYuan", beanYuan,
                "totalPrepaidCoverage", totalPrepaid,
                "note", "用户储值/银票/掼豆属预收款，专户留痕，实际消耗时才确认收入（BP§8.3）"
        ));
        return out;
    }

    /* ===================== 首屏固定 8 数 KPI（BP §15.7） ===================== */

    public Map<String, Object> kpi8() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        long dau = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_member WHERE last_login_time >= ? OR update_time >= ?", Long.class, todayStart, todayStart));
        long newRealAuth = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_member_real_auth WHERE status = 1 AND audit_time >= ?", Long.class, todayStart));
        long totalMatches = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_match", Long.class));
        long filledMatches = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_match WHERE status IN (1,2) OR joined_count >= max_players", Long.class));
        double fillRate = totalMatches == 0 ? 100.0 : Math.round(filledMatches * 1000.0 / totalMatches) / 10.0;

        long eventCount = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_event", Long.class));
        long totalSignups = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_event_signup WHERE status <> 2", Long.class));
        double avgPlayers = eventCount == 0 ? 0.0 : Math.round(totalSignups * 10.0 / eventCount) / 10.0;

        long memberTotal = Math.max(1, nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_member WHERE status = 0", Long.class)));
        long paidMembers = nvl(jdbc.queryForObject(
                "SELECT COUNT(DISTINCT id) FROM gd_member WHERE (vip_plan_code <> 'FREE' AND (vip_expire_time IS NULL OR vip_expire_time > NOW())) " +
                "OR id IN (SELECT member_id FROM gd_member_card WHERE status = 0 AND expire_time > NOW())", Long.class));
        double vipConvRate = Math.round(paidMembers * 1000.0 / memberTotal) / 10.0;

        long authApplies = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_member_real_auth", Long.class));
        BigDecimal splitTotal = bd(jdbc.queryForObject("SELECT IFNULL(SUM(gross_amount),0) FROM gd_event_split_ledger WHERE status = 0", BigDecimal.class));
        long openComplaints = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_complaint WHERE status IN (0,1)", Long.class));

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dau", dau);
        m.put("newRealAuth", newRealAuth);
        m.put("matchFillRate", fillRate);
        m.put("avgEventPlayers", avgPlayers);
        m.put("vipConvRate", vipConvRate);
        m.put("eventCount", eventCount);
        m.put("authApplyCount", authApplies);
        m.put("splitTotal", splitTotal);
        m.put("openComplaints", openComplaints);
        return m;
    }

    /* ===================== 门店 4 项月度考核与红黄牌（BP §15.7） ===================== */

    @Transactional(rollbackFor = Exception.class)
    public List<GdStoreAssessment> runStoreAssessment(String periodRaw) {
        YearMonth ym = parsePeriod(periodRaw);
        String prevPeriod = ym.minusMonths(1).toString();
        LocalDateTime start = ym.atDay(1).atStartOfDay();
        LocalDateTime end = ym.plusMonths(1).atDay(1).atStartOfDay();

        List<GdBase> bases = baseMapper.selectList(new LambdaQueryWrapper<GdBase>().eq(GdBase::getStatus, 0).orderByAsc(GdBase::getSort, GdBase::getId));
        List<GdStoreAssessment> out = new ArrayList<>();
        for (GdBase b : bases) {
            long mAll = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_match WHERE base_id = ? AND create_time >= ? AND create_time < ?", Long.class, b.getId(), start, end));
            long mOk = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_match WHERE base_id = ? AND status IN (1,2) AND create_time >= ? AND create_time < ?", Long.class, b.getId(), start, end));
            BigDecimal fill = mAll == 0 ? new BigDecimal("100.00") : pct(mOk, mAll);

            long vUsers = nvl(jdbc.queryForObject("SELECT COUNT(DISTINCT member_id) FROM gd_verify_record WHERE base_id = ? AND status = 0 AND create_time >= ? AND create_time < ?", Long.class, b.getId(), start, end));
            long repeatUsers = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM (SELECT member_id FROM gd_verify_record WHERE base_id = ? AND status = 0 AND create_time >= ? AND create_time < ? GROUP BY member_id HAVING COUNT(*) >= 2) t", Long.class, b.getId(), start, end));
            BigDecimal repurchase = vUsers == 0 ? new BigDecimal("50.00") : pct(repeatUsers, vUsers);

            long cmp = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_complaint WHERE target_type='BASE' AND target_id = ? AND create_time >= ? AND create_time < ?", Long.class, b.getId(), start, end));
            long tx = Math.max(1, vUsers + mAll);
            BigDecimal cmpRate = cmp == 0 ? BigDecimal.ZERO.setScale(2) : pct(cmp, tx);

            long sAll = nvl(jdbc.queryForObject("SELECT COUNT(*) FROM gd_table_session WHERE base_id = ? AND status = 1 AND create_time >= ? AND create_time < ?", Long.class, b.getId(), start, end));
            long sOnline = sAll == 0 ? 0L : nvl(jdbc.queryForObject(
                    "SELECT COUNT(*) FROM gd_table_session WHERE base_id = ? AND status = 1 AND pay_method IN ('BALANCE','SILVER','MOCK_WX','CARD_FREE','WX') AND create_time >= ? AND create_time < ?",
                    Long.class, b.getId(), start, end));
            BigDecimal onlineRate = sAll == 0 ? new BigDecimal("100.00") : pct(sOnline, sAll);

            List<String> fails = new ArrayList<>();
            if (fill.compareTo(new BigDecimal("70")) < 0) fails.add("成局率<70%");
            if (repurchase.compareTo(new BigDecimal("40")) < 0) fails.add("复购率<40%");
            if (cmpRate.compareTo(new BigDecimal("3")) > 0) fails.add("投诉率>3%");
            if (onlineRate.compareTo(new BigDecimal("80")) < 0) fails.add("线上结算<80%");

            boolean pass = fails.isEmpty();
            GdStoreAssessment prev = assessMapper.selectOne(new LambdaQueryWrapper<GdStoreAssessment>()
                    .eq(GdStoreAssessment::getPeriod, prevPeriod).eq(GdStoreAssessment::getBaseId, b.getId()).last("limit 1"));
            int consec = pass ? 0 : ((prev == null ? 0 : prev.getConsecFailMonths()) + 1);
            int level = consec >= 3 ? 2 : (consec == 2 ? 1 : 0);

            GdStoreAssessment a = assessMapper.selectOne(new LambdaQueryWrapper<GdStoreAssessment>()
                    .eq(GdStoreAssessment::getPeriod, ym.toString()).eq(GdStoreAssessment::getBaseId, b.getId()).last("limit 1"));
            if (a == null) a = new GdStoreAssessment();
            a.setPeriod(ym.toString());
            a.setBaseId(b.getId());
            a.setBaseName(b.getName());
            a.setMatchFillRate(fill);
            a.setRepurchaseRate(repurchase);
            a.setComplaintRate(cmpRate);
            a.setOnlineSettleRate(onlineRate);
            a.setPassed(pass ? 1 : 0);
            a.setConsecFailMonths(consec);
            a.setActionLevel(level);
            a.setFailReasons(pass ? "全部达标" : String.join("；", fails));
            if (a.getId() == null) assessMapper.insert(a); else assessMapper.updateById(a);
            out.add(a);
        }
        return out;
    }

    public List<GdStoreAssessment> listAssessments(String period) {
        String p = (period == null || period.isBlank()) ? YearMonth.now().toString() : period.trim();
        return assessMapper.selectList(new LambdaQueryWrapper<GdStoreAssessment>()
                .eq(GdStoreAssessment::getPeriod, p).orderByDesc(GdStoreAssessment::getActionLevel).orderByAsc(GdStoreAssessment::getBaseId));
    }

    /* ===================== 约局自动取消未成局 + 赛后 24h 复盘推送（BP §7.5） ===================== */

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Integer> processMatchAutoCancelAndRecap() {
        LocalDateTime now = LocalDateTime.now();
        int canceled = 0, recapped = 0;
        List<GdMatch> recruiting = matchMapper.selectList(new LambdaQueryWrapper<GdMatch>().eq(GdMatch::getStatus, 0));
        for (GdMatch m : recruiting) {
            int hrs = m.getAutoCancelHours() == null ? 2 : m.getAutoCancelHours();
            int minP = m.getMinPlayers() == null ? 4 : m.getMinPlayers();
            if (hrs > 0 && m.getStartTime() != null && m.getStartTime().minusHours(hrs).isBefore(now)
                    && (m.getJoinedCount() == null ? 0 : m.getJoinedCount()) < minP) {
                matchMapper.update(null, new LambdaUpdateWrapper<GdMatch>()
                        .eq(GdMatch::getId, m.getId()).eq(GdMatch::getStatus, 0).set(GdMatch::getStatus, 3));
                GdMatch alt = matchMapper.selectOne(new LambdaQueryWrapper<GdMatch>()
                        .eq(GdMatch::getStatus, 0).gt(GdMatch::getStartTime, now).ne(GdMatch::getId, m.getId())
                        .orderByDesc(GdMatch::getJoinedCount).last("limit 1"));
                String tip = alt == null ? "欢迎在首页重新发起约局。" : ("推荐邻近局：【" + alt.getTitle() + "】(" + alt.getJoinedCount() + "/" + alt.getMaxPlayers() + "人)。");
                for (GdMatchMember mm : matchMemberMapper.selectList(new LambdaQueryWrapper<GdMatchMember>()
                        .eq(GdMatchMember::getMatchId, m.getId()).eq(GdMatchMember::getStatus, 0))) {
                    notifyService.send(mm.getMemberId(), NotifyService.TYPE_SYSTEM, "未达最低成局人数自动取消",
                            "您报名的【" + m.getTitle() + "】因开局前未满 " + minP + " 人已自动取消（不扣信用分，如有预付将原路退回）。" + tip, m.getId(), false);
                }
                canceled++;
            }
        }
        List<GdMatch> ended = matchMapper.selectList(new LambdaQueryWrapper<GdMatch>()
                .eq(GdMatch::getStatus, 2).eq(GdMatch::getRecapSent, 0)
                .ge(GdMatch::getStartTime, now.minusHours(48)));
        for (GdMatch m : ended) {
            matchMapper.update(null, new LambdaUpdateWrapper<GdMatch>().eq(GdMatch::getId, m.getId()).set(GdMatch::getRecapSent, 1));
            for (GdMatchMember mm : matchMemberMapper.selectList(new LambdaQueryWrapper<GdMatchMember>()
                    .eq(GdMatchMember::getMatchId, m.getId()).eq(GdMatchMember::getStatus, 0))) {
                notifyService.send(mm.getMemberId(), NotifyService.TYPE_SYSTEM, "赛后 24 小时复盘提醒",
                        "【" + m.getTitle() + "】已结束！欢迎前往评价同桌搭档、查看战绩并用 AI 助手复盘关键手牌。", m.getId(), false);
            }
            recapped++;
        }
        return Map.of("autoCanceled", canceled, "recapSent", recapped);
    }

    /* ===================== 投诉 24h SLA 与封号 7 日申诉（BP §15.4） ===================== */

    @Transactional(rollbackFor = Exception.class)
    public GdComplaint submitComplaint(Long memberId, GdComplaint in) {
        if (in == null) throw new BizException("请填写投诉/申诉内容");
        int tt = in.getTicketType() == null ? 1 : in.getTicketType();
        if (tt < 1 || tt > 4) throw new BizException("工单类型不合法（1~4）");
        if (in.getTitle() == null || in.getTitle().isBlank()) throw new BizException("请填写投诉/申诉标题");
        String title = in.getTitle().trim();
        if (title.length() > 100) throw new BizException("标题不能超过 100 字");
        if (in.getContent() == null || in.getContent().trim().length() < 6) throw new BizException("请填写至少 6 个字的详细说明");
        String content = in.getContent().trim();
        if (content.length() > 1000) throw new BizException("详细说明不能超过 1000 字");
        int slaHours = Math.max(1, (int) configService.getLong("gd.complaint.slaHours", 24));
        GdComplaint c = new GdComplaint();
        c.setTicketNo("CMP" + LocalDateTime.now().format(NO_FMT) + String.format("%04d", ThreadLocalRandom.current().nextInt(10000)));
        c.setTicketType(tt);
        c.setMemberId(memberId);
        c.setTargetType(in.getTargetType() == null ? null : in.getTargetType().trim().toUpperCase(Locale.ROOT));
        c.setTargetId(in.getTargetId());
        c.setTitle(title);
        c.setContent(content);
        c.setEvidenceImages(in.getEvidenceImages());
        c.setSlaDeadline(LocalDateTime.now().plusHours(slaHours));
        c.setMemberConfirmed(0);
        c.setStatus(0);
        complaintMapper.insert(c);
        return c;
    }

    public List<GdComplaint> myComplaints(Long memberId) {
        return complaintMapper.selectList(new LambdaQueryWrapper<GdComplaint>()
                .eq(GdComplaint::getMemberId, memberId).orderByDesc(GdComplaint::getId).last("limit 30"));
    }

    @Transactional(rollbackFor = Exception.class)
    public GdComplaint replyComplaint(Long id, String note, String operator) {
        GdComplaint c = complaintMapper.selectById(id);
        if (c == null) throw new BizException("工单不存在");
        if (note == null || note.isBlank()) throw new BizException("请填写首次响应说明");
        int updated = complaintMapper.update(null, new LambdaUpdateWrapper<GdComplaint>()
                .eq(GdComplaint::getId, id).in(GdComplaint::getStatus, 0, 1)
                .set(GdComplaint::getStatus, 1)
                .set(GdComplaint::getFirstReplyBy, operator)
                .set(GdComplaint::getFirstReplyTime, c.getFirstReplyTime() == null ? LocalDateTime.now() : c.getFirstReplyTime())
                .set(GdComplaint::getFirstReplyNote, note.trim()));
        if (updated == 0) throw new BizException("该工单已裁定或已归档，无法重复响应");
        notifyService.send(c.getMemberId(), NotifyService.TYPE_SYSTEM, "投诉/申诉已受理响应",
                "工单 " + c.getTicketNo() + " 回复：" + note.trim(), c.getId(), false);
        return complaintMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public GdComplaint ruleComplaint(Long id, String action, String note, String operator) {
        GdComplaint c = complaintMapper.selectById(id);
        if (c == null) throw new BizException("工单不存在");
        assertSegregation(c.getFirstReplyBy(), operator, "工单最终裁定");
        String act = action == null ? "WARN" : action.trim().toUpperCase(Locale.ROOT);
        if (!VALID_RULING_ACTIONS.contains(act)) {
            throw new BizException("不支持的裁定动作：" + act + "（可选：" + String.join("/", VALID_RULING_ACTIONS) + "）");
        }
        int updated = complaintMapper.update(null, new LambdaUpdateWrapper<GdComplaint>()
                .eq(GdComplaint::getId, id).in(GdComplaint::getStatus, 0, 1)
                .set(GdComplaint::getStatus, 2)
                .set(GdComplaint::getRulingAction, act)
                .set(GdComplaint::getRulingNote, (note == null || note.isBlank()) ? "已裁定" : note.trim())
                .set(GdComplaint::getRulingBy, operator)
                .set(GdComplaint::getRulingTime, LocalDateTime.now()));
        if (updated == 0) throw new BizException("该工单已裁定或已归档，禁止重复篡改");
        if ("UNBAN".equals(act)) {
            memberMapper.update(null, new LambdaUpdateWrapper<GdMember>()
                    .eq(GdMember::getId, c.getMemberId()).set(GdMember::getStatus, 0));
        }
        notifyService.send(c.getMemberId(), NotifyService.TYPE_SYSTEM, "投诉/申诉裁定通知",
                "工单 " + c.getTicketNo() + " 裁定：" + act + " · " + (note == null ? "" : note.trim()), c.getId(), false);
        return complaintMapper.selectById(id);
    }

    @Transactional(rollbackFor = Exception.class)
    public GdComplaint confirmComplaint(Long id, Long memberId) {
        GdComplaint c = complaintMapper.selectById(id);
        if (c == null || !memberId.equals(c.getMemberId())) throw new BizException(403, "无权操作该工单");
        int updated = complaintMapper.update(null, new LambdaUpdateWrapper<GdComplaint>()
                .eq(GdComplaint::getId, id).eq(GdComplaint::getStatus, 2)
                .set(GdComplaint::getMemberConfirmed, 1).set(GdComplaint::getStatus, 3));
        if (updated == 0) throw new BizException("仅已裁定状态的工单可确认归档");
        return complaintMapper.selectById(id);
    }

    private static LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) return LocalDate.now();
        try { return LocalDate.parse(raw.trim()); }
        catch (DateTimeParseException ex) { throw new BizException("日期格式应为 yyyy-MM-dd"); }
    }

    private static YearMonth parsePeriod(String raw) {
        if (raw == null || raw.isBlank()) return YearMonth.now();
        try { return YearMonth.parse(raw.trim()); }
        catch (DateTimeParseException ex) { throw new BizException("月份格式应为 yyyy-MM"); }
    }

    private static BigDecimal bd(Object v) {
        if (v == null) return BigDecimal.ZERO.setScale(2);
        return new BigDecimal(String.valueOf(v)).setScale(2, RoundingMode.HALF_UP);
    }
    private static long nvl(Long v) { return v == null ? 0L : v; }
    private static BigDecimal pct(long a, long b) {
        return BigDecimal.valueOf(a * 100.0 / Math.max(1, b)).setScale(2, RoundingMode.HALF_UP);
    }
    private static BigDecimal sum(List<GdEventSplitLedger> list, java.util.function.Function<GdEventSplitLedger, BigDecimal> fn) {
        BigDecimal t = BigDecimal.ZERO;
        for (GdEventSplitLedger x : list) { BigDecimal v = fn.apply(x); if (v != null) t = t.add(v); }
        return t.setScale(2, RoundingMode.HALF_UP);
    }
}
