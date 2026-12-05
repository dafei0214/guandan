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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 两级代理与分享推广核心引擎（M16 · 奖励币种：掼豆 beans）：
 * - 严格两级封顶：每笔注册/消费最多 2 个受益人（直属推广人 + 链上最近的一个代理）
 * - 无入门费；奖励不以发展代理计酬，仅基于真实注册与有效实付消费
 * - 奖励发放至掼豆账户（仅可兑券，不影响段位/竞技积分，不可提现）
 * - 储值充值不发奖，消费余额时发奖；线下收款默认不计入（gd.promo.offlineCount=0）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PromoBizService {
    public static final int BIZ_REG = 1, BIZ_FIRST = 2, BIZ_ORDER = 3;
    public static final int ROLE_NEW = 1, ROLE_MEMBER = 2, ROLE_AGENT = 3, ROLE_REGION = 4;
    public static final int RW_PENDING = 0, RW_SETTLED = 1, RW_REVERSED = 2;
    public static final int AG_NORMAL = 0, AG_DISABLED = 1, AG_QUIT = 2;

    private final GdAgentMapper agentMapper;
    private final GdAgentApplyMapper applyMapper;
    private final GdPromoChannelMapper channelMapper;
    private final GdPromoRelationMapper relationMapper;
    private final GdPromoVisitMapper visitMapper;
    private final GdPromoRuleMapper ruleMapper;
    private final GdPromoRewardMapper rewardMapper;
    private final GdPromoRiskMapper riskMapper;
    private final GdMemberMapper memberMapper;
    private final BeanService beanService;
    private final NotifyService notifyService;
    private final ConfigService configService;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    private static int nzInt(Integer v) { return v == null ? 0 : Math.max(0, v); }
    private static BigDecimal nzDec(BigDecimal v) { return v == null || v.signum() < 0 ? BigDecimal.ZERO : v; }
    private static long toLong(Object v) { return v == null ? 0L : ((Number) v).longValue(); }

    private int cfgInt(String k, int def) { return (int) configService.getLong(k, def); }
    private BigDecimal cfgDec(String k, String def) {
        try { return new BigDecimal(configService.get(k, def)); } catch (Exception e) { return new BigDecimal(def); }
    }
    private static boolean blank(String s) { return s == null || s.isBlank(); }

    /** 当前生效规则（找不到则按设计文档默认值兜底） */
    public GdPromoRule activeRule() {
        GdPromoRule r = ruleMapper.selectOne(new LambdaQueryWrapper<GdPromoRule>()
                .eq(GdPromoRule::getStatus, 0).orderByDesc(GdPromoRule::getId).last("limit 1"));
        if (r != null) return r;
        GdPromoRule d = new GdPromoRule();
        d.setVersion("V2026.1"); d.setName("默认两级推广规则");
        d.setNewUserBeans(20);
        d.setMemberRegBeans(20); d.setMemberFirstBeans(50); d.setMemberOrderRate(new BigDecimal("5.00"));
        d.setAgentRegBeans(30); d.setAgentFirstBeans(80); d.setAgentOrderRate(new BigDecimal("10.00"));
        d.setRegionRegBeans(5); d.setRegionFirstBeans(20); d.setRegionOrderRate(new BigDecimal("3.00"));
        d.setSettleDays(cfgInt("gd.promo.settleDays", 7));
        return d;
    }

    /** 查询会员的在营代理身份 */
    public GdAgent activeAgent(Long memberId) {
        if (memberId == null) return null;
        return agentMapper.selectOne(new LambdaQueryWrapper<GdAgent>()
                .eq(GdAgent::getMemberId, memberId).eq(GdAgent::getStatus, AG_NORMAL).last("limit 1"));
    }

    /** 推导推广链：[agentL2MemberId, agentL1MemberId] */
    public Long[] deriveChain(Long promoterId) {
        GdAgent ag = activeAgent(promoterId);
        if (ag != null) {
            if (Integer.valueOf(1).equals(ag.getLevel())) {
                return new Long[]{null, promoterId};
            }
            Long l1Mid = null;
            if (ag.getParentAgentId() != null) {
                GdAgent p = agentMapper.selectById(ag.getParentAgentId());
                if (p != null && Integer.valueOf(AG_NORMAL).equals(p.getStatus())) l1Mid = p.getMemberId();
            }
            return new Long[]{promoterId, l1Mid};
        }
        GdPromoRelation pr = relationMapper.selectOne(new LambdaQueryWrapper<GdPromoRelation>()
                .eq(GdPromoRelation::getMemberId, promoterId).last("limit 1"));
        if (pr == null) return new Long[]{null, null};
        Long l2 = pr.getAgentL2Id() != null && activeAgent(pr.getAgentL2Id()) != null ? pr.getAgentL2Id() : null;
        Long l1 = pr.getAgentL1Id() != null && activeAgent(pr.getAgentL1Id()) != null ? pr.getAgentL1Id() : null;
        return new Long[]{l2, l1};
    }

    /** 计算第二受益人（链上最近代理，保证最多 2 个受益人） */
    public Long nearestRegionAgent(Long promoterId, Long agentL2Id, Long agentL1Id) {
        GdAgent ag = activeAgent(promoterId);
        if (ag != null) {
            if (Integer.valueOf(1).equals(ag.getLevel())) return null; // 一级代理直推无第二份
            // 二级代理直推：给其上级一级代理
            if (agentL1Id != null && !agentL1Id.equals(promoterId) && activeAgent(agentL1Id) != null) return agentL1Id;
            if (ag.getParentAgentId() != null) {
                GdAgent p = agentMapper.selectById(ag.getParentAgentId());
                if (p != null && Integer.valueOf(AG_NORMAL).equals(p.getStatus()) && !p.getMemberId().equals(promoterId)) {
                    return p.getMemberId();
                }
            }
            return null;
        }
        // 普通会员直推：有二级给二级，否则给一级（二者只给一个！）
        if (agentL2Id != null && !agentL2Id.equals(promoterId) && activeAgent(agentL2Id) != null) return agentL2Id;
        if (agentL1Id != null && !agentL1Id.equals(promoterId) && activeAgent(agentL1Id) != null) return agentL1Id;
        return null;
    }

    /** 检查是否会形成循环关系（沿 promoterId 向上追溯是否出现 memberId） */
    public boolean createsCycle(Long memberId, Long promoterId) {
        if (memberId == null || promoterId == null) return false;
        if (memberId.equals(promoterId)) return true;
        Set<Long> visited = new HashSet<>();
        Long cur = promoterId;
        for (int i = 0; i < 30 && cur != null; i++) {
            if (!visited.add(cur)) break;
            if (memberId.equals(cur)) return true;
            GdPromoRelation r = relationMapper.selectOne(new LambdaQueryWrapper<GdPromoRelation>()
                    .select(GdPromoRelation::getPromoterId).eq(GdPromoRelation::getMemberId, cur).last("limit 1"));
            cur = r == null ? null : r.getPromoterId();
        }
        return false;
    }

    public void recordRisk(Long memberId, String code, String detail, int handled) {
        GdPromoRisk rk = new GdPromoRisk();
        rk.setMemberId(memberId);
        rk.setRuleCode(code);
        rk.setDetail(detail.length() > 290 ? detail.substring(0, 290) : detail);
        rk.setHandled(handled);
        riskMapper.insert(rk);
    }

    /** 校验某受益人本月剩余推广掼豆额度（对受益人会员行加 FOR UPDATE 锁消除并发 TOCTOU） */
    private int clampByMonthCap(Long beneficiaryId, int want) {
        if (want <= 0) return 0;
        memberMapper.selectOne(new LambdaQueryWrapper<GdMember>().select(GdMember::getId)
                .eq(GdMember::getId, beneficiaryId).last("FOR UPDATE"));
        GdAgent ag = activeAgent(beneficiaryId);
        int cap = ag == null ? cfgInt("gd.promo.member.monthCap", 2000)
                : (Integer.valueOf(1).equals(ag.getLevel()) ? cfgInt("gd.promo.agent.monthCap.l1", 30000) : cfgInt("gd.promo.agent.monthCap.l2", 10000));
        if (cap <= 0) return want;
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        int used = (int) toLong(jdbc.queryForObject(
                "SELECT IFNULL(SUM(beans),0) FROM gd_promo_reward WHERE beneficiary_id=? AND status IN (?,?) AND create_time >= ?",
                Long.class, beneficiaryId, RW_PENDING, RW_SETTLED, monthStart));
        int left = Math.max(0, cap - used);
        if (left == 0) {
            recordRisk(beneficiaryId, "MONTH_CAP", "本月推广掼豆已达上限 " + cap + "，本次欲发 " + want + " 豆已截断", 2);
            return 0;
        }
        return Math.min(want, left);
    }

    /** 记录分享/打开访问日志 */
    public void recordVisit(String promoCode, String channelCode, String visitorKey, String eventType, String ip, String scene, Long targetId) {
        String evt = blank(eventType) ? "open" : eventType.trim();
        GdPromoVisit v = new GdPromoVisit();
        v.setPromoCode(blank(promoCode) ? null : promoCode.trim().toUpperCase());
        v.setChannelCode(blank(channelCode) ? null : channelCode.trim().toUpperCase());
        v.setVisitorKey(blank(visitorKey) ? ip : visitorKey);
        v.setEventType(evt);
        v.setIp(ip);
        v.setScene(blank(scene) ? "home" : scene);
        v.setTargetId(targetId);
        visitMapper.insert(v);
        if ("open".equals(evt) && !blank(channelCode)) {
            channelMapper.update(null, new LambdaUpdateWrapper<GdPromoChannel>()
                    .eq(GdPromoChannel::getCode, channelCode.trim().toUpperCase())
                    .setSql("visit_count = IFNULL(visit_count,0) + 1"));
        }
    }

    /** 解析推广人（优先推广码，其次渠道码） */
    public GdMember resolvePromoter(String promoCode, String channelCode) {
        if (!blank(promoCode)) {
            GdMember m = memberMapper.selectOne(new LambdaQueryWrapper<GdMember>()
                    .eq(GdMember::getInviteCode, promoCode.trim().toUpperCase()).last("limit 1"));
            if (m != null) return m;
        }
        if (!blank(channelCode)) {
            GdPromoChannel ch = channelMapper.selectOne(new LambdaQueryWrapper<GdPromoChannel>()
                    .eq(GdPromoChannel::getCode, channelCode.trim().toUpperCase()).eq(GdPromoChannel::getStatus, 0).last("limit 1"));
            if (ch != null) return memberMapper.selectById(ch.getOwnerMemberId());
        }
        return null;
    }

    /**
     * 新会员注册归属绑定 + 注册掼豆即时发放（幂等）。
     * 自邀 / 成环写入风控记录并跳过绑定。
     */
    @Transactional(rollbackFor = Exception.class)
    public GdPromoRelation bindOnRegister(Long newMemberId, String promoCode, String channelCode, String bindSource, String ip) {
        if (newMemberId == null) return null;
        GdPromoRelation exist = relationMapper.selectOne(new LambdaQueryWrapper<GdPromoRelation>()
                .eq(GdPromoRelation::getMemberId, newMemberId).last("limit 1"));
        if (exist != null) return exist;

        GdMember promoter = resolvePromoter(promoCode, channelCode);
        if (promoter == null) return null;

        if (promoter.getId().equals(newMemberId)) {
            recordRisk(newMemberId, "SELF_INVITE", "会员尝试使用本人推广码注册/绑定（code=" + promoCode + "），已拦截", 2);
            return null;
        }
        if (createsCycle(newMemberId, promoter.getId())) {
            recordRisk(newMemberId, "CYCLE", "绑定推广人 " + promoter.getId() + " 会形成循环链路，已拦截", 2);
            return null;
        }
        if (!blank(ip)) {
            long ipCnt = visitMapper.selectCount(new LambdaQueryWrapper<GdPromoVisit>()
                    .eq(GdPromoVisit::getEventType, "register").eq(GdPromoVisit::getIp, ip)
                    .ge(GdPromoVisit::getCreateTime, LocalDateTime.now().minusHours(1)));
            if (ipCnt >= 5) {
                recordRisk(newMemberId, "IP_BURST", "同 IP " + ip + " 1小时内推广注册已达 " + (ipCnt + 1) + " 次", 0);
            }
        }

        Long[] chain = deriveChain(promoter.getId());
        LocalDateTime now = LocalDateTime.now();
        int lockDays = cfgInt("gd.promo.lockDays", 365);
        String normCh = blank(channelCode) ? null : channelCode.trim().toUpperCase();

        GdPromoRelation rel = new GdPromoRelation();
        rel.setMemberId(newMemberId);
        rel.setPromoterId(promoter.getId());
        rel.setAgentL2Id(chain[0]);
        rel.setAgentL1Id(chain[1]);
        rel.setChannelCode(normCh);
        rel.setBindTime(now);
        rel.setLockExpire(now.plusDays(lockDays));
        rel.setBindSource(blank(bindSource) ? "code" : bindSource);
        rel.setFirstOrderDone(0);
        try {
            relationMapper.insert(rel);
        } catch (DuplicateKeyException e) {
            return relationMapper.selectOne(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getMemberId, newMemberId).last("limit 1"));
        }

        // 同步写入 gd_member.inviter_id
        memberMapper.update(null, new LambdaUpdateWrapper<GdMember>()
                .eq(GdMember::getId, newMemberId).isNull(GdMember::getInviterId).set(GdMember::getInviterId, promoter.getId()));

        if (normCh != null) {
            channelMapper.update(null, new LambdaUpdateWrapper<GdPromoChannel>()
                    .eq(GdPromoChannel::getCode, normCh).setSql("reg_count = IFNULL(reg_count,0) + 1"));
        }
        recordVisit(promoter.getInviteCode(), normCh, "m-" + newMemberId, "register", ip, "register", newMemberId);

        // 发放注册掼豆奖励（立即入账）
        GdPromoRule rule = activeRule();
        String regNo = "REG_" + newMemberId;

        // 1) 新人注册掼豆
        if (rule.getNewUserBeans() != null && rule.getNewUserBeans() > 0) {
            insertAndSettleRegReward(regNo, newMemberId, newMemberId, ROLE_NEW, rule.getVersion(), rule.getNewUserBeans(), "受邀注册新人奖励");
        }
        // 2) 第一受益人：直属推广人
        GdAgent pAgent = activeAgent(promoter.getId());
        if (pAgent != null) {
            int got = clampByMonthCap(promoter.getId(), rule.getAgentRegBeans() == null ? 30 : rule.getAgentRegBeans());
            if (got > 0) {
                insertAndSettleRegReward(regNo, newMemberId, promoter.getId(), ROLE_AGENT, rule.getVersion(), got, "直推新人注册奖励（代理）");
            }
        } else {
            int dailyLimit = cfgInt("gd.promo.member.dailyReg", 10);
            long todayCnt = rewardMapper.selectCount(new LambdaQueryWrapper<GdPromoReward>()
                    .eq(GdPromoReward::getBeneficiaryId, promoter.getId())
                    .eq(GdPromoReward::getBizType, BIZ_REG)
                    .eq(GdPromoReward::getRoleType, ROLE_MEMBER)
                    .in(GdPromoReward::getStatus, RW_PENDING, RW_SETTLED)
                    .ge(GdPromoReward::getCreateTime, LocalDate.now().atStartOfDay()));
            if (dailyLimit > 0 && todayCnt >= dailyLimit) {
                recordRisk(promoter.getId(), "DAILY_CAP", "普通会员当日注册奖励人数已达上限 " + dailyLimit + " 人", 2);
            } else {
                int got = clampByMonthCap(promoter.getId(), rule.getMemberRegBeans() == null ? 20 : rule.getMemberRegBeans());
                if (got > 0) {
                    insertAndSettleRegReward(regNo, newMemberId, promoter.getId(), ROLE_MEMBER, rule.getVersion(), got, "直推新人注册奖励");
                }
            }
        }
        // 3) 第二受益人：链上最近代理（最多 2 个受益人）
        Long regionMid = nearestRegionAgent(promoter.getId(), chain[0], chain[1]);
        if (regionMid != null) {
            int got = clampByMonthCap(regionMid, rule.getRegionRegBeans() == null ? 5 : rule.getRegionRegBeans());
            if (got > 0) {
                insertAndSettleRegReward(regNo, newMemberId, regionMid, ROLE_REGION, rule.getVersion(), got, "区域代理注册奖励");
            }
        }
        return rel;
    }

    private void insertAndSettleRegReward(String orderNo, Long sourceMid, Long benMid, int role, String version, int beans, String remark) {
        LocalDateTime now = LocalDateTime.now();
        GdPromoReward rw = new GdPromoReward();
        rw.setBizType(BIZ_REG); rw.setOrderNo(orderNo); rw.setSourceMemberId(sourceMid); rw.setBeneficiaryId(benMid);
        rw.setRoleType(role); rw.setRuleVersion(version); rw.setOrderAmount(BigDecimal.ZERO);
        rw.setBeans(beans); rw.setStatus(RW_SETTLED); rw.setSettleTime(now); rw.setSettledAt(now); rw.setRemark(remark);
        try {
            rewardMapper.insert(rw);
            beanService.change(benMid, beans, BeanService.S_PROMO, "PROMO_REG", rw.getId(), remark + "（" + version + "）");
        } catch (DuplicateKeyException ignored) { /* 幂等 */ }
    }

    /** 订阅统一支付成功事件：按两级封顶规则计算待入账推广掼豆 */
    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void onOrderPaid(OrderPaidEvent e) {
        if (e == null || !e.isEligibleForPromo() || e.getMemberId() == null || e.getPayAmount() == null) return;
        if (e.isOffline() && cfgInt("gd.promo.offlineCount", 0) == 0) return;
        BigDecimal minOrder = cfgDec("gd.promo.minOrder", "10");
        if (e.getPayAmount().compareTo(minOrder) < 0) return;

        GdPromoRelation rel = relationMapper.selectOne(new LambdaQueryWrapper<GdPromoRelation>()
                .eq(GdPromoRelation::getMemberId, e.getMemberId()).last("limit 1"));
        if (rel == null) return;
        LocalDateTime now = LocalDateTime.now();
        if (rel.getLockExpire() != null && rel.getLockExpire().isBefore(now)) return;

        // 原子抢占首单标记，杜绝并发两笔支付同时发放 BIZ_FIRST 奖励
        boolean first = false;
        if (!Integer.valueOf(1).equals(rel.getFirstOrderDone())) {
            int claimed = relationMapper.update(null, new LambdaUpdateWrapper<GdPromoRelation>()
                    .eq(GdPromoRelation::getId, rel.getId())
                    .and(w -> w.eq(GdPromoRelation::getFirstOrderDone, 0).or().isNull(GdPromoRelation::getFirstOrderDone))
                    .set(GdPromoRelation::getFirstOrderDone, 1).set(GdPromoRelation::getFirstOrderTime, now));
            first = claimed > 0;
        }
        int bizType = first ? BIZ_FIRST : BIZ_ORDER;
        GdPromoRule rule = activeRule();
        int settleDays = rule.getSettleDays() != null ? rule.getSettleDays() : cfgInt("gd.promo.settleDays", 7);
        int orderCap = cfgInt("gd.promo.orderCap", 200);
        LocalDateTime settleAt = now.plusDays(Math.max(0, settleDays));
        BigDecimal amt = e.getPayAmount();

        // 第一受益人：直属推广人
        GdAgent pAgent = activeAgent(rel.getPromoterId());
        boolean isAg = pAgent != null;
        int fixed1 = first ? nzInt(isAg ? rule.getAgentFirstBeans() : rule.getMemberFirstBeans()) : 0;
        BigDecimal rate1 = nzDec(isAg ? rule.getAgentOrderRate() : rule.getMemberOrderRate());
        int pct1 = amt.multiply(rate1).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).intValue();
        int want1 = fixed1 + pct1;
        if (orderCap > 0) want1 = Math.min(want1, orderCap);
        int got1 = clampByMonthCap(rel.getPromoterId(), want1);
        if (got1 > 0) {
            String desc = (first ? "首单奖励：固定" + fixed1 + " + " : "消费奖励：") + "实付¥" + BalanceService.money(amt) + "×" + rate1.stripTrailingZeros().toPlainString() + "%";
            insertPendingReward(bizType, e.getOrderNo(), e.getMemberId(), rel.getPromoterId(), isAg ? ROLE_AGENT : ROLE_MEMBER, rule.getVersion(), amt, got1, settleAt, desc);
        }

        // 第二受益人：链上最近代理（严格最多 2 个受益人）
        Long regionMid = nearestRegionAgent(rel.getPromoterId(), rel.getAgentL2Id(), rel.getAgentL1Id());
        if (regionMid != null) {
            int fixed2 = first ? nzInt(rule.getRegionFirstBeans()) : 0;
            BigDecimal rate2 = nzDec(rule.getRegionOrderRate());
            int pct2 = amt.multiply(rate2).divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP).intValue();
            int want2 = fixed2 + pct2;
            if (orderCap > 0) want2 = Math.min(want2, orderCap);
            int got2 = clampByMonthCap(regionMid, want2);
            if (got2 > 0) {
                String desc = (first ? "区域首单奖励：固定" + fixed2 + " + " : "区域消费奖励：") + "实付¥" + BalanceService.money(amt) + "×" + rate2.stripTrailingZeros().toPlainString() + "%";
                insertPendingReward(bizType, e.getOrderNo(), e.getMemberId(), regionMid, ROLE_REGION, rule.getVersion(), amt, got2, settleAt, desc);
            }
        }

        if (first) {
            if (!blank(rel.getChannelCode())) {
                channelMapper.update(null, new LambdaUpdateWrapper<GdPromoChannel>()
                        .eq(GdPromoChannel::getCode, rel.getChannelCode()).setSql("order_count = IFNULL(order_count,0) + 1"));
            }
            GdMember pm = memberMapper.selectById(rel.getPromoterId());
            recordVisit(pm == null ? null : pm.getInviteCode(), rel.getChannelCode(), "m-" + e.getMemberId(), "first_order", null, "order", e.getBizId());
        }
    }

    private void insertPendingReward(int bizType, String orderNo, Long sourceMid, Long benMid, int role, String version, BigDecimal amt, int beans, LocalDateTime settleAt, String remark) {
        GdPromoReward rw = new GdPromoReward();
        rw.setBizType(bizType); rw.setOrderNo(orderNo); rw.setSourceMemberId(sourceMid); rw.setBeneficiaryId(benMid);
        rw.setRoleType(role); rw.setRuleVersion(version); rw.setOrderAmount(amt);
        rw.setBeans(beans); rw.setStatus(RW_PENDING); rw.setSettleTime(settleAt); rw.setRemark(remark);
        try {
            rewardMapper.insert(rw);
        } catch (DuplicateKeyException ignored) { /* 同一订单幂等 */ }
    }

    /** 订阅统一订单退款事件：待入账直接取消，已入账扣回（余额不足记负数） */
    @EventListener
    @Transactional(rollbackFor = Exception.class)
    public void onOrderRefunded(OrderRefundedEvent e) {
        if (e == null || blank(e.getOrderNo())) return;
        List<GdPromoReward> rows = rewardMapper.selectList(new LambdaQueryWrapper<GdPromoReward>()
                .eq(GdPromoReward::getOrderNo, e.getOrderNo()).in(GdPromoReward::getStatus, RW_PENDING, RW_SETTLED));
        if (rows.isEmpty()) return;
        String reason = "订单退款冲回" + (blank(e.getReason()) ? "" : "：" + e.getReason());
        boolean quick = false;
        for (GdPromoReward rw : rows) {
            if (rw.getCreateTime() != null && rw.getCreateTime().isAfter(LocalDateTime.now().minusHours(2))) quick = true;
            doReverse(rw, reason);
        }
        if (quick && e.getMemberId() != null) {
            recordRisk(e.getMemberId(), "QUICK_REFUND", "订单 " + e.getOrderNo() + " 支付后 2 小时内退款，关联推广掼豆已冲回", 2);
        }
    }

    private void doReverse(GdPromoReward rw, String reason) {
        int oldStatus = rw.getStatus();
        String safeReason = reason == null ? "冲回" : (reason.length() > 250 ? reason.substring(0, 250) : reason);
        int n = rewardMapper.update(null, new LambdaUpdateWrapper<GdPromoReward>()
                .eq(GdPromoReward::getId, rw.getId()).eq(GdPromoReward::getStatus, oldStatus)
                .set(GdPromoReward::getStatus, RW_REVERSED).set(GdPromoReward::getReverseReason, safeReason));
        if (n == 0) return;
        if (oldStatus == RW_SETTLED && rw.getBeans() != null && rw.getBeans() > 0) {
            beanService.changeAllowNegative(rw.getBeneficiaryId(), -rw.getBeans(), BeanService.S_REVERT,
                    "PROMO_REV", rw.getId(), safeReason + "（单号 " + rw.getOrderNo() + "）");
        }
    }

    /** 定时任务：结算所有到期的待入账推广掼豆 */
    @Transactional(rollbackFor = Exception.class)
    public int settleDueRewards() {
        List<GdPromoReward> due = rewardMapper.selectList(new LambdaQueryWrapper<GdPromoReward>()
                .eq(GdPromoReward::getStatus, RW_PENDING).le(GdPromoReward::getSettleTime, LocalDateTime.now()));
        int count = 0;
        for (GdPromoReward rw : due) {
            if (doSettle(rw)) count++;
        }
        return count;
    }

    /** 后台单笔立即入账（演示/运营加速） */
    @Transactional(rollbackFor = Exception.class)
    public void settleSingle(Long rewardId) {
        GdPromoReward rw = rewardMapper.selectById(rewardId);
        if (rw == null) throw new BizException("奖励记录不存在");
        if (!Integer.valueOf(RW_PENDING).equals(rw.getStatus())) throw new BizException("只有待入账的奖励可以入账");
        doSettle(rw);
    }

    private boolean doSettle(GdPromoReward rw) {
        int n = rewardMapper.update(null, new LambdaUpdateWrapper<GdPromoReward>()
                .eq(GdPromoReward::getId, rw.getId()).eq(GdPromoReward::getStatus, RW_PENDING)
                .set(GdPromoReward::getStatus, RW_SETTLED).set(GdPromoReward::getSettledAt, LocalDateTime.now()));
        if (n == 0) return false;
        beanService.change(rw.getBeneficiaryId(), rw.getBeans(), BeanService.S_PROMO,
                "PROMO_ORD", rw.getId(), "推广奖励入账：" + rw.getOrderNo() + "（" + rw.getRuleVersion() + "）");
        notifyService.send(rw.getBeneficiaryId(), NotifyService.TYPE_SYSTEM, "推广掼豆已入账",
                "您有一笔推广奖励 +" + rw.getBeans() + " 掼豆已入账（单号 " + rw.getOrderNo() + "），可在签到与掼豆页兑换免费畅玩券。", rw.getId(), false);
        return true;
    }

    /** 后台手工冲正 */
    @Transactional(rollbackFor = Exception.class)
    public void reverseReward(Long rewardId, String reason) {
        GdPromoReward rw = rewardMapper.selectById(rewardId);
        if (rw == null) throw new BizException("奖励记录不存在");
        if (Integer.valueOf(RW_REVERSED).equals(rw.getStatus())) throw new BizException("该记录已冲回");
        doReverse(rw, "平台手工冲正：" + (blank(reason) ? "运营复核调整" : reason));
    }

    // ==================== 代理申请、审核、解约 ====================

    public void checkCityExclusive(String city, Long excludeAgentId) {
        if (cfgInt("gd.agent.cityExclusive", 1) != 1 || blank(city)) return;
        long cnt = agentMapper.selectCount(new LambdaQueryWrapper<GdAgent>()
                .eq(GdAgent::getLevel, 1).eq(GdAgent::getCity, city.trim()).eq(GdAgent::getStatus, AG_NORMAL)
                .ne(excludeAgentId != null, GdAgent::getId, excludeAgentId));
        if (cnt > 0) throw new BizException("【" + city.trim() + "】已存在在营一级城市代理（当前开启城市独家保护）");
    }

    @Transactional(rollbackFor = Exception.class)
    public GdAgentApply applyAgent(Long memberId, GdAgentApply in) {
        if (activeAgent(memberId) != null) throw new BizException("您已是平台代理，无需重复申请");
        if (applyMapper.selectCount(new LambdaQueryWrapper<GdAgentApply>()
                .eq(GdAgentApply::getMemberId, memberId).eq(GdAgentApply::getAuditStatus, 0)) > 0) {
            throw new BizException("您有待审核的代理申请，请耐心等待");
        }
        if (blank(in.getRealName()) || blank(in.getPhone()) || blank(in.getCity())) {
            throw new BizException("请完整填写姓名、联系电话与申请城市");
        }
        if (!in.getPhone().matches("^1\\d{10}$")) throw new BizException("手机号格式不正确");
        int lv = Integer.valueOf(1).equals(in.getApplyLevel()) ? 1 : 2;
        if (lv == 1) {
            checkCityExclusive(in.getCity(), null);
            in.setParentAgentId(null);
            in.setL1Status(0);
        } else if (in.getParentAgentId() != null) {
            GdAgent p = agentMapper.selectById(in.getParentAgentId());
            if (p == null || !Integer.valueOf(1).equals(p.getLevel()) || !Integer.valueOf(AG_NORMAL).equals(p.getStatus())) {
                throw new BizException("所选一级代理无效或已停用");
            }
            in.setCity(p.getCity());
            in.setL1Status(0);
        }
        in.setId(null);
        in.setMemberId(memberId);
        in.setApplyLevel(lv);
        in.setAuditStatus(0);
        applyMapper.insert(in);
        if (lv == 2 && in.getParentAgentId() != null) {
            GdAgent p = agentMapper.selectById(in.getParentAgentId());
            if (p != null) {
                notifyService.send(p.getMemberId(), NotifyService.TYPE_SYSTEM, "收到新的二级代理申请",
                        in.getRealName() + " 申请成为您旗下的二级区县/推广员（" + in.getCity() + (blank(in.getDistrict()) ? "" : "·" + in.getDistrict()) + "），请前往代理工作台初审。", in.getId(), false);
            }
        }
        return in;
    }

    /** 一级代理初审挂靠自己的二级代理申请 */
    @Transactional(rollbackFor = Exception.class)
    public void l1ReviewApply(Long l1MemberId, Long applyId, boolean approve, String remark) {
        GdAgent l1 = activeAgent(l1MemberId);
        if (l1 == null || !Integer.valueOf(1).equals(l1.getLevel())) throw new BizException(403, "仅一级城市代理可初审");
        GdAgentApply ap = applyMapper.selectById(applyId);
        if (ap == null || !l1.getId().equals(ap.getParentAgentId())) throw new BizException("申请记录不存在");
        if (!Integer.valueOf(0).equals(ap.getAuditStatus())) throw new BizException("平台已完成终审");
        ap.setL1Status(approve ? 1 : 2);
        ap.setL1Remark(remark);
        if (!approve) {
            ap.setAuditStatus(2);
            ap.setAuditRemark("一级代理拒绝：" + (blank(remark) ? "暂不符合区域招募条件" : remark));
            ap.setAuditTime(LocalDateTime.now());
        }
        applyMapper.updateById(ap);
        notifyService.send(ap.getMemberId(), NotifyService.TYPE_SYSTEM,
                approve ? "代理申请初审通过" : "代理申请未通过",
                approve ? "您申请的二级代理已获城市代理同意，等待平台终审开通。" : "一级代理未通过您的申请：" + (blank(remark) ? "-" : remark), ap.getId(), false);
    }

    /** 平台终审代理申请 */
    @Transactional(rollbackFor = Exception.class)
    public void adminAuditApply(Long applyId, boolean approve, String remark, String operator) {
        GdAgentApply ap = applyMapper.selectById(applyId);
        if (ap == null) throw new BizException("申请不存在");
        if (!Integer.valueOf(0).equals(ap.getAuditStatus())) throw new BizException("该申请已审核");
        ap.setAuditStatus(approve ? 1 : 2);
        ap.setAuditRemark(remark);
        ap.setAuditBy(operator);
        ap.setAuditTime(LocalDateTime.now());
        if (approve) {
            if (Integer.valueOf(1).equals(ap.getApplyLevel())) {
                checkCityExclusive(ap.getCity(), null);
            }
            GdAgent exist = agentMapper.selectOne(new LambdaQueryWrapper<GdAgent>().eq(GdAgent::getMemberId, ap.getMemberId()).last("limit 1"));
            if (exist == null) {
                GdAgent ag = new GdAgent();
                ag.setMemberId(ap.getMemberId());
                ag.setLevel(ap.getApplyLevel());
                ag.setParentAgentId(ap.getParentAgentId());
                ag.setProvince(ap.getProvince());
                ag.setCity(ap.getCity());
                ag.setDistrict(ap.getDistrict());
                ag.setStatus(AG_NORMAL);
                ag.setSignTime(LocalDateTime.now());
                ag.setRemark("申请审核通过开通");
                agentMapper.insert(ag);
            } else {
                exist.setLevel(ap.getApplyLevel());
                exist.setParentAgentId(ap.getParentAgentId());
                exist.setProvince(ap.getProvince());
                exist.setCity(ap.getCity());
                exist.setDistrict(ap.getDistrict());
                exist.setStatus(AG_NORMAL);
                exist.setSignTime(LocalDateTime.now());
                exist.setQuitTime(null);
                agentMapper.updateById(exist);
            }
            notifyService.send(ap.getMemberId(), NotifyService.TYPE_SYSTEM, "代理身份已开通",
                    "恭喜！您的" + (ap.getApplyLevel() == 1 ? "一级城市代理" : "二级区县/推广员") + "（" + ap.getCity() + "）已审核通过，可在“推广中心”进入代理工作台。", ap.getId(), false);
        } else {
            notifyService.send(ap.getMemberId(), NotifyService.TYPE_SYSTEM, "代理申请被驳回",
                    "您的代理申请未通过：" + (blank(remark) ? "暂不符合条件" : remark), ap.getId(), false);
        }
        applyMapper.updateById(ap);
    }

    /** 代理退出/解约：按参数或指定模式转移名下会员代理链（历史奖励不受影响） */
    @Transactional(rollbackFor = Exception.class)
    public int quitAgent(Long agentId, String mode, String reason) {
        GdAgent ag = agentMapper.selectById(agentId);
        if (ag == null) throw new BizException("代理不存在");
        String m = blank(mode) ? configService.get("gd.agent.quitTransfer", "parent") : mode;
        ag.setStatus(AG_QUIT);
        ag.setQuitTime(LocalDateTime.now());
        ag.setRemark((blank(ag.getRemark()) ? "" : ag.getRemark() + " | ") + "解约(" + m + ")：" + (blank(reason) ? "-" : reason));
        agentMapper.updateById(ag);

        int moved = 0;
        if (Integer.valueOf(2).equals(ag.getLevel())) {
            Long parentMid = null;
            if ("parent".equalsIgnoreCase(m) && ag.getParentAgentId() != null) {
                GdAgent p = agentMapper.selectById(ag.getParentAgentId());
                if (p != null && Integer.valueOf(AG_NORMAL).equals(p.getStatus())) parentMid = p.getMemberId();
            }
            LambdaUpdateWrapper<GdPromoRelation> uw = new LambdaUpdateWrapper<GdPromoRelation>()
                    .eq(GdPromoRelation::getAgentL2Id, ag.getMemberId())
                    .set(GdPromoRelation::getAgentL2Id, null);
            if ("platform".equalsIgnoreCase(m)) {
                uw.set(GdPromoRelation::getAgentL1Id, null);
            } else if (parentMid != null) {
                uw.set(GdPromoRelation::getAgentL1Id, parentMid);
            }
            moved = relationMapper.update(null, uw);
        } else {
            // 一级代理解约：旗下二级代理转为无上级，名下会员 L1 置空（转归平台）
            agentMapper.update(null, new LambdaUpdateWrapper<GdAgent>()
                    .eq(GdAgent::getParentAgentId, ag.getId()).set(GdAgent::getParentAgentId, null));
            moved = relationMapper.update(null, new LambdaUpdateWrapper<GdPromoRelation>()
                    .eq(GdPromoRelation::getAgentL1Id, ag.getMemberId()).set(GdPromoRelation::getAgentL1Id, null));
        }
        return moved;
    }

    /** 一级代理启停旗下二级代理 */
    @Transactional(rollbackFor = Exception.class)
    public void toggleL2ByL1(Long l1MemberId, Long l2AgentId, boolean enable) {
        GdAgent l1 = activeAgent(l1MemberId);
        if (l1 == null || !Integer.valueOf(1).equals(l1.getLevel())) throw new BizException(403, "仅一级代理可管理旗下二级代理");
        GdAgent l2 = agentMapper.selectById(l2AgentId);
        if (l2 == null || !l1.getId().equals(l2.getParentAgentId())) throw new BizException("该二级代理不在您名下");
        if (Integer.valueOf(AG_QUIT).equals(l2.getStatus())) throw new BizException("已解约代理无法直接启用");
        l2.setStatus(enable ? AG_NORMAL : AG_DISABLED);
        agentMapper.updateById(l2);
    }

    /** 运营人工改绑会员归属（需填原因，拦截自邀与成环） */
    @Transactional(rollbackFor = Exception.class)
    public GdPromoRelation rebindRelation(Long memberId, Long newPromoterId, String reason, String operator) {
        if (blank(reason)) throw new BizException("人工改绑必须填写原因");
        if (memberId.equals(newPromoterId)) {
            recordRisk(memberId, "SELF_INVITE", "人工改绑触发自邀（操作人：" + operator + "）", 2);
            throw new BizException("不能将推广人改为会员本人");
        }
        if (memberMapper.selectById(newPromoterId) == null) throw new BizException("新推广人不存在");
        if (createsCycle(memberId, newPromoterId)) {
            recordRisk(memberId, "CYCLE", "人工改绑至 " + newPromoterId + " 会形成循环（操作人：" + operator + "）", 2);
            throw new BizException("改绑将形成循环推广关系，已拦截");
        }
        Long[] chain = deriveChain(newPromoterId);
        GdPromoRelation rel = relationMapper.selectOne(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getMemberId, memberId).last("limit 1"));
        String note = LocalDate.now() + " " + operator + " 改绑至#" + newPromoterId + "（" + reason.trim() + "）";
        if (rel == null) {
            rel = new GdPromoRelation();
            rel.setMemberId(memberId); rel.setPromoterId(newPromoterId);
            rel.setAgentL2Id(chain[0]); rel.setAgentL1Id(chain[1]);
            rel.setBindTime(LocalDateTime.now()); rel.setLockExpire(LocalDateTime.now().plusDays(cfgInt("gd.promo.lockDays", 365)));
            rel.setBindSource("admin"); rel.setFirstOrderDone(0); rel.setRemark(note);
            relationMapper.insert(rel);
        } else {
            rel.setPromoterId(newPromoterId);
            rel.setAgentL2Id(chain[0]); rel.setAgentL1Id(chain[1]);
            rel.setRemark(blank(rel.getRemark()) ? note : (rel.getRemark() + "；" + note));
            relationMapper.updateById(rel);
        }
        memberMapper.update(null, new LambdaUpdateWrapper<GdMember>().eq(GdMember::getId, memberId).set(GdMember::getInviterId, newPromoterId));
        return rel;
    }

    /** 推广渠道新增 */
    public GdPromoChannel createChannel(Long ownerMemberId, String name, String scene, Long targetId) {
        if (blank(name)) throw new BizException("请填写渠道名称");
        if (channelMapper.selectCount(new LambdaQueryWrapper<GdPromoChannel>().eq(GdPromoChannel::getOwnerMemberId, ownerMemberId)) >= 30) {
            throw new BizException("最多创建 30 个推广渠道");
        }
        GdMember m = memberMapper.selectById(ownerMemberId);
        String prefix = (m != null && !blank(m.getInviteCode()) ? m.getInviteCode() : "CH" + ownerMemberId);
        String code = prefix + "-" + (10 + new Random().nextInt(90));
        for (int i = 0; i < 8 && channelMapper.selectCount(new LambdaQueryWrapper<GdPromoChannel>().eq(GdPromoChannel::getCode, code)) > 0; i++) {
            code = prefix + "-" + (100 + new Random().nextInt(900));
        }
        GdPromoChannel ch = new GdPromoChannel();
        ch.setCode(code.toUpperCase());
        ch.setOwnerMemberId(ownerMemberId);
        ch.setName(name.trim());
        ch.setScene(blank(scene) ? "home" : scene.trim());
        ch.setTargetId(targetId);
        ch.setVisitCount(0); ch.setRegCount(0); ch.setOrderCount(0); ch.setStatus(0);
        channelMapper.insert(ch);
        return ch;
    }

    /** 发布规则版本（其余生效版本自动归档） */
    @Transactional(rollbackFor = Exception.class)
    public void publishRule(Long id) {
        GdPromoRule r = ruleMapper.selectById(id);
        if (r == null) throw new BizException("规则不存在");
        ruleMapper.update(null, new LambdaUpdateWrapper<GdPromoRule>().eq(GdPromoRule::getStatus, 0).set(GdPromoRule::getStatus, 2));
        r.setStatus(0);
        r.setPublishTime(LocalDateTime.now());
        ruleMapper.updateById(r);
    }

    /** H5 推广中心汇总 */
    public Map<String, Object> memberCenter(Long memberId) {
        GdMember m = memberMapper.selectById(memberId);
        GdAgent ag = activeAgent(memberId);
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();

        long totalTeam = relationMapper.selectCount(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getPromoterId, memberId));
        long todayInvite = relationMapper.selectCount(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getPromoterId, memberId).ge(GdPromoRelation::getBindTime, todayStart));
        long monthInvite = relationMapper.selectCount(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getPromoterId, memberId).ge(GdPromoRelation::getBindTime, monthStart));
        long firstDone = relationMapper.selectCount(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getPromoterId, memberId).eq(GdPromoRelation::getFirstOrderDone, 1));

        List<GdPromoReward> myRw = rewardMapper.selectList(new LambdaQueryWrapper<GdPromoReward>().eq(GdPromoReward::getBeneficiaryId, memberId));
        long pendingBeans = myRw.stream().filter(x -> Integer.valueOf(RW_PENDING).equals(x.getStatus())).mapToLong(x -> x.getBeans() == null ? 0 : x.getBeans()).sum();
        long settledBeans = myRw.stream().filter(x -> Integer.valueOf(RW_SETTLED).equals(x.getStatus())).mapToLong(x -> x.getBeans() == null ? 0 : x.getBeans()).sum();
        long monthBeans = myRw.stream().filter(x -> !Integer.valueOf(RW_REVERSED).equals(x.getStatus()) && x.getCreateTime() != null && !x.getCreateTime().isBefore(monthStart)).mapToLong(x -> x.getBeans() == null ? 0 : x.getBeans()).sum();

        GdAgentApply latestApply = applyMapper.selectOne(new LambdaQueryWrapper<GdAgentApply>()
                .eq(GdAgentApply::getMemberId, memberId).orderByDesc(GdAgentApply::getId).last("limit 1"));

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("inviteCode", m.getInviteCode());
        res.put("nickname", m.getNickname());
        res.put("beans", m.getBeans() == null ? 0 : m.getBeans());
        res.put("agent", ag);
        res.put("latestApply", latestApply);
        res.put("totalTeam", totalTeam);
        res.put("todayInvite", todayInvite);
        res.put("monthInvite", monthInvite);
        res.put("firstDone", firstDone);
        res.put("pendingBeans", pendingBeans);
        res.put("settledBeans", settledBeans);
        res.put("monthBeans", monthBeans);
        res.put("rule", activeRule());
        res.put("minOrder", cfgDec("gd.promo.minOrder", "10"));
        res.put("orderCap", cfgInt("gd.promo.orderCap", 200));
        res.put("lockDays", cfgInt("gd.promo.lockDays", 365));
        res.put("monthCap", ag == null ? cfgInt("gd.promo.member.monthCap", 2000) : (ag.getLevel() == 1 ? cfgInt("gd.promo.agent.monthCap.l1", 30000) : cfgInt("gd.promo.agent.monthCap.l2", 10000)));
        return res;
    }

    /** H5 代理工作台数据 */
    public Map<String, Object> agentDashboard(Long memberId) {
        GdAgent ag = activeAgent(memberId);
        if (ag == null) throw new BizException(403, "您当前不是在营代理");
        boolean isL1 = Integer.valueOf(1).equals(ag.getLevel());

        LambdaQueryWrapper<GdPromoRelation> rq = new LambdaQueryWrapper<>();
        if (isL1) rq.eq(GdPromoRelation::getAgentL1Id, memberId);
        else rq.eq(GdPromoRelation::getAgentL2Id, memberId);
        List<GdPromoRelation> rels = relationMapper.selectList(rq.orderByDesc(GdPromoRelation::getBindTime));

        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        long regionTotal = rels.size();
        long regionMonth = rels.stream().filter(r -> r.getBindTime() != null && !r.getBindTime().isBefore(monthStart)).count();
        long regionFirst = rels.stream().filter(r -> Integer.valueOf(1).equals(r.getFirstOrderDone())).count();
        double firstRate = regionTotal == 0 ? 0.0 : Math.round(regionFirst * 1000.0 / regionTotal) / 10.0;

        List<GdPromoReward> myRw = rewardMapper.selectList(new LambdaQueryWrapper<GdPromoReward>().eq(GdPromoReward::getBeneficiaryId, memberId));
        long pendingBeans = myRw.stream().filter(x -> Integer.valueOf(RW_PENDING).equals(x.getStatus())).mapToLong(GdPromoReward::getBeans).sum();
        long settledBeans = myRw.stream().filter(x -> Integer.valueOf(RW_SETTLED).equals(x.getStatus())).mapToLong(GdPromoReward::getBeans).sum();

        List<GdPromoChannel> channels = channelMapper.selectList(new LambdaQueryWrapper<GdPromoChannel>()
                .eq(GdPromoChannel::getOwnerMemberId, memberId).orderByDesc(GdPromoChannel::getId));

        List<Map<String, Object>> l2List = new ArrayList<>();
        List<GdAgentApply> pendingL2Applies = new ArrayList<>();
        if (isL1) {
            List<GdAgent> subs = agentMapper.selectList(new LambdaQueryWrapper<GdAgent>()
                    .eq(GdAgent::getParentAgentId, ag.getId()).orderByAsc(GdAgent::getStatus).orderByDesc(GdAgent::getId));
            Map<Long, GdMember> mm = subs.isEmpty() ? Map.of() : memberMapper.selectBatchIds(subs.stream().map(GdAgent::getMemberId).toList())
                    .stream().collect(Collectors.toMap(GdMember::getId, x -> x));
            for (GdAgent s : subs) {
                GdMember sm = mm.get(s.getMemberId());
                long cnt = rels.stream().filter(r -> s.getMemberId().equals(r.getAgentL2Id())).count();
                long fd = rels.stream().filter(r -> s.getMemberId().equals(r.getAgentL2Id()) && Integer.valueOf(1).equals(r.getFirstOrderDone())).count();
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", s.getId()); row.put("memberId", s.getMemberId());
                row.put("nickname", sm == null ? "-" : sm.getNickname());
                row.put("phone", sm == null ? "-" : PrivacyService.maskPhone(sm.getPhone()));
                row.put("district", blank(s.getDistrict()) ? "不分区推广员" : s.getDistrict());
                row.put("status", s.getStatus()); row.put("teamCount", cnt); row.put("firstCount", fd);
                l2List.add(row);
            }
            pendingL2Applies = applyMapper.selectList(new LambdaQueryWrapper<GdAgentApply>()
                    .eq(GdAgentApply::getParentAgentId, ag.getId()).eq(GdAgentApply::getAuditStatus, 0).eq(GdAgentApply::getL1Status, 0)
                    .orderByDesc(GdAgentApply::getId));
            pendingL2Applies.forEach(a -> a.setPhone(PrivacyService.maskPhone(a.getPhone())));
        }

        // 最近 20 位区域会员（手机号脱敏）
        List<GdPromoRelation> topRels = rels.stream().limit(20).toList();
        Map<Long, GdMember> rmm = topRels.isEmpty() ? Map.of() : memberMapper.selectBatchIds(topRels.stream().map(GdPromoRelation::getMemberId).toList())
                .stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        List<Map<String, Object>> members = topRels.stream().map(r -> {
            GdMember rm = rmm.get(r.getMemberId());
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("memberId", r.getMemberId());
            m.put("nickname", rm == null ? "-" : rm.getNickname());
            m.put("phone", rm == null ? "-" : PrivacyService.maskPhone(rm.getPhone()));
            m.put("bindTime", r.getBindTime());
            m.put("firstOrderDone", r.getFirstOrderDone());
            m.put("channelCode", r.getChannelCode());
            m.put("direct", memberId.equals(r.getPromoterId()));
            return m;
        }).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("agent", ag);
        res.put("regionTotal", regionTotal);
        res.put("regionMonth", regionMonth);
        res.put("regionFirst", regionFirst);
        res.put("firstRate", firstRate);
        res.put("pendingBeans", pendingBeans);
        res.put("settledBeans", settledBeans);
        res.put("channels", channels);
        res.put("l2List", l2List);
        res.put("pendingL2Applies", pendingL2Applies);
        res.put("members", members);
        return res;
    }

    /** PC 后台推广报表（SQL GROUP BY 聚合 + 去重渠道打开漏斗，杜绝全表扫描与 O(N²)） */
    public Map<String, Object> report() {
        long totalMembers = memberMapper.selectCount(null);
        Map<String, Object> relTot = jdbc.queryForMap(
                "SELECT COUNT(*) total, SUM(CASE WHEN first_order_done=1 THEN 1 ELSE 0 END) first_cnt FROM gd_promo_relation");
        long promoMembers = toLong(relTot.get("total"));
        long firstOrders = toLong(relTot.get("first_cnt"));

        List<GdPromoChannel> topCh = channelMapper.selectList(
                new LambdaQueryWrapper<GdPromoChannel>().orderByDesc(GdPromoChannel::getRegCount).last("limit 10"));
        long chVisits = toLong(jdbc.queryForObject("SELECT IFNULL(SUM(visit_count),0) FROM gd_promo_channel", Long.class));
        long logShare = visitMapper.selectCount(new LambdaQueryWrapper<GdPromoVisit>().eq(GdPromoVisit::getEventType, "share"));
        // 仅累加无 channel_code 的直接打开日志，避免与 gd_promo_channel.visit_count 重复计算
        long logDirectOpen = toLong(jdbc.queryForObject(
                "SELECT COUNT(*) FROM gd_promo_visit WHERE event_type='open' AND (channel_code IS NULL OR channel_code='')", Long.class));
        long totalOpen = chVisits + logDirectOpen;

        Map<String, Object> rwTot = jdbc.queryForMap(
                "SELECT " +
                "IFNULL(SUM(CASE WHEN status=? THEN beans ELSE 0 END),0) pending_b, " +
                "IFNULL(SUM(CASE WHEN status=? THEN beans ELSE 0 END),0) settled_b, " +
                "IFNULL(SUM(CASE WHEN status=? THEN beans ELSE 0 END),0) reversed_b " +
                "FROM gd_promo_reward", RW_PENDING, RW_SETTLED, RW_REVERSED);
        long pendingBeans = toLong(rwTot.get("pending_b"));
        long settledBeans = toLong(rwTot.get("settled_b"));
        long reversedBeans = toLong(rwTot.get("reversed_b"));
        long riskUnhandled = riskMapper.selectCount(new LambdaQueryWrapper<GdPromoRisk>().eq(GdPromoRisk::getHandled, 0));

        // 批量聚合 L1 / L2 团队与首单数、受益人累计豆数
        Map<Long, long[]> l1Stats = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT agent_l1_id mid, COUNT(*) cnt, SUM(CASE WHEN first_order_done=1 THEN 1 ELSE 0 END) fd " +
                "FROM gd_promo_relation WHERE agent_l1_id IS NOT NULL GROUP BY agent_l1_id")) {
            l1Stats.put(toLong(r.get("mid")), new long[]{toLong(r.get("cnt")), toLong(r.get("fd"))});
        }
        Map<Long, long[]> l2Stats = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT agent_l2_id mid, COUNT(*) cnt, SUM(CASE WHEN first_order_done=1 THEN 1 ELSE 0 END) fd " +
                "FROM gd_promo_relation WHERE agent_l2_id IS NOT NULL GROUP BY agent_l2_id")) {
            l2Stats.put(toLong(r.get("mid")), new long[]{toLong(r.get("cnt")), toLong(r.get("fd"))});
        }
        Map<Long, Long> benBeans = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT beneficiary_id mid, IFNULL(SUM(beans),0) b FROM gd_promo_reward WHERE status <> ? GROUP BY beneficiary_id", RW_REVERSED)) {
            benBeans.put(toLong(r.get("mid")), toLong(r.get("b")));
        }

        // 代理排行
        List<GdAgent> agents = agentMapper.selectList(new LambdaQueryWrapper<GdAgent>().ne(GdAgent::getStatus, AG_QUIT));
        Map<Long, GdMember> am = agents.isEmpty() ? Map.of() : memberMapper.selectBatchIds(agents.stream().map(GdAgent::getMemberId).toList())
                .stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        List<Map<String, Object>> agentRank = agents.stream().map(a -> {
            long[] st = Integer.valueOf(1).equals(a.getLevel())
                    ? l1Stats.getOrDefault(a.getMemberId(), new long[2])
                    : l2Stats.getOrDefault(a.getMemberId(), new long[2]);
            long beans = benBeans.getOrDefault(a.getMemberId(), 0L);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("agentId", a.getId()); row.put("nickname", am.containsKey(a.getMemberId()) ? am.get(a.getMemberId()).getNickname() : "-");
            row.put("level", a.getLevel()); row.put("region", a.getCity() + (blank(a.getDistrict()) ? "" : "·" + a.getDistrict()));
            row.put("teamCount", st[0]); row.put("firstCount", st[1]); row.put("beans", beans);
            return row;
        }).sorted((x, y) -> Long.compare((Long) y.get("beans"), (Long) x.get("beans"))).toList();

        // 城市排行
        Map<String, long[]> cityAgg = new LinkedHashMap<>();
        for (GdAgent a : agents) {
            if (!Integer.valueOf(1).equals(a.getLevel())) continue;
            long[] v = cityAgg.computeIfAbsent(a.getCity(), k -> new long[3]);
            long[] st = l1Stats.getOrDefault(a.getMemberId(), new long[2]);
            v[0] += st[0];
            v[1] += st[1];
            v[2] += benBeans.getOrDefault(a.getMemberId(), 0L);
        }
        List<Map<String, Object>> cityRank = cityAgg.entrySet().stream().map(e -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("city", e.getKey()); row.put("members", e.getValue()[0]); row.put("firstOrders", e.getValue()[1]); row.put("beans", e.getValue()[2]);
            return row;
        }).sorted((x, y) -> Long.compare((Long) y.get("members"), (Long) x.get("members"))).toList();

        // 按月掼豆发放成本（SQL 聚合）
        List<Map<String, Object>> byMonth = jdbc.queryForList(
                "SELECT DATE_FORMAT(create_time, '%Y-%m') m, IFNULL(SUM(beans),0) b " +
                "FROM gd_promo_reward WHERE status <> ? AND create_time IS NOT NULL GROUP BY m ORDER BY m", RW_REVERSED)
                .stream().map(r -> Map.<String, Object>of("month", String.valueOf(r.get("m")), "beans", toLong(r.get("b")))).toList();

        // 角色发放占比（SQL 聚合）
        Map<Integer, Long> roleBeans = new HashMap<>();
        for (Map<String, Object> r : jdbc.queryForList(
                "SELECT role_type rt, IFNULL(SUM(beans),0) b FROM gd_promo_reward WHERE status <> ? GROUP BY role_type", RW_REVERSED)) {
            if (r.get("rt") != null) roleBeans.put(((Number) r.get("rt")).intValue(), toLong(r.get("b")));
        }
        Map<Integer, String> rn = Map.of(1, "新人本人", 2, "直属会员", 3, "直属代理", 4, "区域代理");
        List<Map<String, Object>> byRole = rn.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> Map.<String, Object>of("role", e.getValue(), "beans", roleBeans.getOrDefault(e.getKey(), 0L))).toList();

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("totalMembers", totalMembers);
        res.put("promoMembers", promoMembers);
        res.put("promoSharePct", totalMembers == 0 ? 0.0 : Math.round(promoMembers * 1000.0 / totalMembers) / 10.0);
        res.put("activeAgents", agents.stream().filter(a -> Integer.valueOf(AG_NORMAL).equals(a.getStatus())).count());
        res.put("pendingBeans", pendingBeans);
        res.put("settledBeans", settledBeans);
        res.put("reversedBeans", reversedBeans);
        res.put("riskUnhandled", riskUnhandled);
        res.put("funnel", List.of(
                Map.of("step", "分享/曝光", "count", Math.max(logShare + chVisits, totalOpen)),
                Map.of("step", "扫码打开(UV)", "count", totalOpen),
                Map.of("step", "推广注册", "count", promoMembers),
                Map.of("step", "首单转化", "count", firstOrders)
        ));
        res.put("agentRank", agentRank);
        res.put("cityRank", cityRank);
        res.put("channelRank", topCh);
        res.put("byMonth", byMonth);
        res.put("byRole", byRole);
        return res;
    }
}
