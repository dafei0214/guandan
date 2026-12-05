package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * 掼豆：每日签到、积分任务与兑换优惠券。
 * 掼豆与竞技积分分开记账：积分只用于排名与段位，掼豆只用于兑换平台免费畅玩券，均不可提现或兑换现金。
 * 分值与次数见参数 gd.bean.*。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BeanService {
    public static final int S_SIGN = 1, S_TASK = 2, S_EXCHANGE = 3, S_ADJUST = 4, S_REVERT = 5, S_PROMO = 6;
    /** 任务：编码、名称、说明、默认掼豆、默认每日次数（0 表示每个业务对象仅一次、不限每日次数） */
    public static final String[][] TASKS = {
            {"MATCH", "完成一场约局", "满员约局正常结束且未爽约，或发起人登记了战绩", "10", "2"},
            {"REVIEW", "局后评价牌友", "给同局牌友打分评价", "3", "3"},
            {"READ", "阅读学堂文章", "在掼蛋学堂读完一篇文章", "2", "3"},
            {"EVENT", "报名一场赛事", "每场赛事只计一次", "10", "0"},
    };
    private final GdMemberMapper memberMapper;
    private final GdBeanLogMapper logMapper;
    private final GdSignInMapper signMapper;
    private final GdCouponTemplateMapper templateMapper;
    private final GdMemberCouponMapper couponMapper;
    private final CouponBizService couponBizService;
    private final ConfigService configService;

    private int cfg(String key, int def) { return (int) configService.getLong(key, def); }

    public int beans(Long memberId) {
        GdMember m = memberMapper.selectById(memberId);
        return m == null || m.getBeans() == null ? 0 : m.getBeans();
    }

    /** 变动掼豆并记流水；扣减时余额不足抛错 */
    @Transactional(rollbackFor = Exception.class)
    public int change(Long memberId, int delta, int source, String taskCode, Long bizId, String remark) {
        if (delta == 0) throw new BizException("变动数量不能为 0");
        LambdaUpdateWrapper<GdMember> uw = new LambdaUpdateWrapper<GdMember>().eq(GdMember::getId, memberId);
        if (delta < 0) uw.apply("IFNULL(beans,0) >= {0}", -delta);
        int n = memberMapper.update(null, uw.setSql("beans = IFNULL(beans,0) + " + delta));
        if (n == 0) throw new BizException(delta < 0 ? "掼豆不足" : "会员不存在");
        int after = beans(memberId);
        GdBeanLog l = new GdBeanLog();
        l.setMemberId(memberId); l.setChangeBeans(delta); l.setAfterBeans(after); l.setSourceType(source);
        l.setTaskCode(taskCode); l.setBizId(bizId); l.setRemark(remark);
        logMapper.insert(l);
        return after;
    }

    /** 变动掼豆（允许扣减为负数，专用于已入账推广奖励因订单退款而冲回，后续奖励自动抵扣） */
    @Transactional(rollbackFor = Exception.class)
    public int changeAllowNegative(Long memberId, int delta, int source, String taskCode, Long bizId, String remark) {
        if (delta == 0) return beans(memberId);
        int n = memberMapper.update(null, new LambdaUpdateWrapper<GdMember>()
                .eq(GdMember::getId, memberId)
                .setSql("beans = IFNULL(beans,0) + " + delta));
        if (n == 0) throw new BizException("会员不存在");
        int after = beans(memberId);
        GdBeanLog l = new GdBeanLog();
        l.setMemberId(memberId); l.setChangeBeans(delta); l.setAfterBeans(after); l.setSourceType(source);
        l.setTaskCode(taskCode); l.setBizId(bizId); l.setRemark(remark);
        logMapper.insert(l);
        return after;
    }

    /* ===================== 签到 ===================== */

    public Map<String, Object> signStatus(Long memberId) {
        LocalDate today = LocalDate.now();
        List<GdSignIn> recent = signMapper.selectList(new LambdaQueryWrapper<GdSignIn>().eq(GdSignIn::getMemberId, memberId)
                .ge(GdSignIn::getSignDate, today.minusDays(6)).orderByAsc(GdSignIn::getSignDate));
        GdSignIn last = signMapper.selectOne(new LambdaQueryWrapper<GdSignIn>().eq(GdSignIn::getMemberId, memberId).orderByDesc(GdSignIn::getSignDate).last("limit 1"));
        boolean signed = last != null && today.equals(last.getSignDate());
        int streak = last == null ? 0 : (today.equals(last.getSignDate()) || today.minusDays(1).equals(last.getSignDate()) ? last.getStreak() : 0);
        Set<LocalDate> done = new HashSet<>();
        recent.forEach(x -> done.add(x.getSignDate()));
        int base = cfg("gd.bean.sign", 5), bonus = cfg("gd.bean.signBonus", 20), cycle = Math.max(2, cfg("gd.bean.signCycle", 7));
        List<Map<String, Object>> days = new ArrayList<>();
        // 展示本轮连续签到周期：第 1 ~ cycle 天
        int pos = signed ? ((streak - 1) % cycle) : (streak % cycle); // 今天在周期中的位置（0 开始）
        for (int i = 0; i < cycle; i++) {
            Map<String, Object> d = new LinkedHashMap<>();
            LocalDate date = today.plusDays(i - pos);
            d.put("day", i + 1); d.put("date", date.toString());
            d.put("beans", base + (i == cycle - 1 ? bonus : 0));
            d.put("signed", date.isAfter(today) ? false : done.contains(date) || (i < pos));
            d.put("today", date.equals(today));
            days.add(d);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("signed", signed); r.put("streak", streak); r.put("days", days); r.put("beans", beans(memberId));
        r.put("total", signMapper.selectCount(new LambdaQueryWrapper<GdSignIn>().eq(GdSignIn::getMemberId, memberId)));
        return r;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> sign(Long memberId) {
        LocalDate today = LocalDate.now();
        if (signMapper.selectCount(new LambdaQueryWrapper<GdSignIn>().eq(GdSignIn::getMemberId, memberId).eq(GdSignIn::getSignDate, today)) > 0)
            throw new BizException("今天已经签到过了");
        GdSignIn last = signMapper.selectOne(new LambdaQueryWrapper<GdSignIn>().eq(GdSignIn::getMemberId, memberId).orderByDesc(GdSignIn::getSignDate).last("limit 1"));
        int streak = last != null && today.minusDays(1).equals(last.getSignDate()) ? last.getStreak() + 1 : 1;
        int cycle = Math.max(2, cfg("gd.bean.signCycle", 7));
        boolean bonusDay = streak % cycle == 0;
        int got = cfg("gd.bean.sign", 5) + (bonusDay ? cfg("gd.bean.signBonus", 20) : 0);
        GdSignIn s = new GdSignIn();
        s.setMemberId(memberId); s.setSignDate(today); s.setStreak(streak); s.setBeans(got);
        try { signMapper.insert(s); } catch (org.springframework.dao.DuplicateKeyException e) { throw new BizException("今天已经签到过了"); }
        int after = change(memberId, got, S_SIGN, "SIGN", s.getId(), "每日签到（连续 " + streak + " 天" + (bonusDay ? "，周期奖励" : "") + "）");
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("streak", streak); r.put("beans", got); r.put("bonus", bonusDay); r.put("total", after);
        return r;
    }

    /* ===================== 任务 ===================== */

    private int taskBeans(String code, String def) { return cfg("gd.bean.task." + code.toLowerCase(), Integer.parseInt(def)); }
    private int taskLimit(String code, String def) { return cfg("gd.bean.limit." + code.toLowerCase(), Integer.parseInt(def)); }

    public List<Map<String, Object>> tasks(Long memberId) {
        List<Map<String, Object>> out = new ArrayList<>();
        LocalDate today = LocalDate.now();
        for (String[] t : TASKS) {
            int limit = taskLimit(t[0], t[4]);
            long done = logMapper.selectCount(new LambdaQueryWrapper<GdBeanLog>().eq(GdBeanLog::getMemberId, memberId).eq(GdBeanLog::getTaskCode, t[0])
                    .ge(limit > 0, GdBeanLog::getCreateTime, today.atStartOfDay()));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", t[0]); m.put("name", t[1]); m.put("desc", t[2]); m.put("beans", taskBeans(t[0], t[3]));
            m.put("limit", limit); m.put("done", done); m.put("finished", limit > 0 && done >= limit);
            out.add(m);
        }
        return out;
    }

    /**
     * 完成任务发放掼豆（由业务事件调用，失败不影响主流程）。
     * 同一任务同一业务对象只奖励一次；有每日次数上限的任务当日达到上限后不再奖励。
     */
    @Transactional(rollbackFor = Exception.class)
    public int complete(Long memberId, String code, Long bizId, String remark) {
        try {
            String[] t = Arrays.stream(TASKS).filter(x -> x[0].equals(code)).findFirst().orElse(null);
            if (t == null || memberId == null) return 0;
            int beans = taskBeans(code, t[3]);
            if (beans <= 0) return 0;
            // 对会员行加 FOR UPDATE 锁，消除并发重复领取同一任务或突破每日上限的 TOCTOU 竞态
            memberMapper.selectOne(new LambdaQueryWrapper<GdMember>().select(GdMember::getId)
                    .eq(GdMember::getId, memberId).last("FOR UPDATE"));
            if (bizId != null && logMapper.selectCount(new LambdaQueryWrapper<GdBeanLog>().eq(GdBeanLog::getMemberId, memberId)
                    .eq(GdBeanLog::getTaskCode, code).eq(GdBeanLog::getBizId, bizId)) > 0) return 0;
            int limit = taskLimit(code, t[4]);
            if (limit > 0 && logMapper.selectCount(new LambdaQueryWrapper<GdBeanLog>().eq(GdBeanLog::getMemberId, memberId).eq(GdBeanLog::getTaskCode, code)
                    .ge(GdBeanLog::getCreateTime, LocalDate.now().atStartOfDay())) >= limit) return 0;
            change(memberId, beans, S_TASK, code, bizId, "任务：" + t[1] + (remark == null ? "" : "（" + remark + "）"));
            return beans;
        } catch (Exception e) {
            log.warn("掼豆任务发放失败 member={} code={}: {}", memberId, code, e.getMessage());
            return 0;
        }
    }

    /* ===================== 兑换 ===================== */

    public List<GdCouponTemplate> goods() {
        return templateMapper.selectList(new LambdaQueryWrapper<GdCouponTemplate>().eq(GdCouponTemplate::getStatus, 0).gt(GdCouponTemplate::getBeanPrice, 0)
                .orderByAsc(GdCouponTemplate::getBeanPrice));
    }

    @Transactional(rollbackFor = Exception.class)
    public GdMemberCoupon exchange(Long memberId, Long templateId) {
        GdCouponTemplate t = templateMapper.selectById(templateId);
        if (t == null || t.getStatus() != 0 || t.getBeanPrice() == null || t.getBeanPrice() <= 0) throw new BizException("该券不支持掼豆兑换");
        int monthly = cfg("gd.bean.exchangeMonthly", 2);
        long used = couponMapper.selectCount(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getMemberId, memberId).eq(GdMemberCoupon::getTemplateId, templateId)
                .eq(GdMemberCoupon::getSource, CouponBizService.SOURCE_BEAN).ge(GdMemberCoupon::getCreateTime, LocalDate.now().withDayOfMonth(1).atStartOfDay()));
        if (monthly > 0 && used >= monthly) throw new BizException("该券每月最多兑换 " + monthly + " 张");
        change(memberId, -t.getBeanPrice(), S_EXCHANGE, null, templateId, "兑换【" + t.getName() + "】");
        return couponBizService.issue(templateId, memberId, CouponBizService.SOURCE_BEAN);
    }
}
