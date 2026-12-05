package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 营销活动：拼团开卡、限时领券。
 * 拼团：团长发起并支付 → 分享给好友参团支付 → 人满成团统一发卡；到期未成团自动退款（模拟支付下直接置为已退款）。
 * 限时领券：活动时间内每人限领 N 张，库存取优惠券模板的发放总量。
 */
@Service
@RequiredArgsConstructor
public class GroupBuyService {
    @org.springframework.beans.factory.annotation.Autowired private GdLikeTaskMapper likeTaskMapper;
    @org.springframework.beans.factory.annotation.Autowired @org.springframework.context.annotation.Lazy private BalanceService balanceService;
    public static final int T_ACTIVITY_GROUP = 1, T_ACTIVITY_COUPON = 2, T_ACTIVITY_LIKE = 3;
    public static final int G_OPEN = 0, G_SUCCESS = 1, G_FAILED = 2;
    private final GdActivityMapper activityMapper;
    private final GdGroupTeamMapper teamMapper;
    private final GdCardOrderMapper orderMapper;
    private final GdCardTypeMapper cardTypeMapper;
    private final GdCouponTemplateMapper templateMapper;
    private final GdMemberCouponMapper couponMapper;
    private final GdMemberMapper memberMapper;
    private final CardBizService cardBizService;
    private final CouponBizService couponBizService;
    private final NotifyService notifyService;
    private final PaymentCenterService paymentCenter;

    public GdActivity activity(Long id) {
        GdActivity a = activityMapper.selectById(id);
        if (a == null || a.getStatus() != 0) throw new BizException("活动不存在或已下线");
        return a;
    }

    public static int phase(GdActivity a) {
        LocalDateTime now = LocalDateTime.now();
        return a.getStartTime() != null && now.isBefore(a.getStartTime()) ? 0 : a.getEndTime() != null && now.isAfter(a.getEndTime()) ? 2 : 1;
    }

    public void fill(List<GdActivity> list, Long memberId) {
        for (GdActivity a : list) {
            a.setPhase(phase(a));
            if (a.getCardTypeId() != null) {
                GdCardType t = cardTypeMapper.selectById(a.getCardTypeId());
                if (t != null) { a.setCardName(t.getName()); a.setOriginPrice(t.getPrice()); a.setFreeTimes(t.getFreeTimes()); a.setValidDays(t.getValidDays()); }
            }
            if (a.getCouponTemplateId() != null) {
                GdCouponTemplate t = templateMapper.selectById(a.getCouponTemplateId());
                if (t != null) {
                    a.setCouponName(t.getName()); a.setFreeTimes(t.getFreeTimes()); a.setValidDays(t.getValidDays());
                    a.setRemainStock(t.getTotalCount() == null || t.getTotalCount() < 0 ? -1 : Math.max(0, t.getTotalCount() - (t.getIssuedCount() == null ? 0 : t.getIssuedCount())));
                }
                if (memberId != null) a.setMyClaimed(a.getActivityType() == T_ACTIVITY_LIKE
                        ? likeTaskMapper.selectCount(new LambdaQueryWrapper<GdLikeTask>().eq(GdLikeTask::getActivityId, a.getId()).eq(GdLikeTask::getMemberId, memberId)).intValue()
                        : claimed(a, memberId));
            }
        }
    }

    public List<GdActivity> list(Long memberId) {
        List<GdActivity> l = activityMapper.selectList(new LambdaQueryWrapper<GdActivity>().eq(GdActivity::getStatus, 0)
                .gt(GdActivity::getEndTime, LocalDateTime.now().minusDays(3)).orderByAsc(GdActivity::getSort).orderByDesc(GdActivity::getId));
        fill(l, memberId);
        l.sort(Comparator.comparing(a -> a.getPhase() == 1 ? 0 : a.getPhase() == 0 ? 1 : 2));
        return l;
    }

    private int claimed(GdActivity a, Long memberId) {
        return Math.toIntExact(couponMapper.selectCount(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getMemberId, memberId)
                .eq(GdMemberCoupon::getTemplateId, a.getCouponTemplateId()).eq(GdMemberCoupon::getSource, CouponBizService.SOURCE_ACTIVITY)
                .ge(a.getStartTime() != null, GdMemberCoupon::getCreateTime, a.getStartTime())));
    }

    /* ===================== 限时领券 ===================== */

    @Transactional(rollbackFor = Exception.class)
    public GdMemberCoupon claim(Long activityId, Long memberId) {
        GdActivity a = activity(activityId);
        if (a.getActivityType() != T_ACTIVITY_COUPON) throw new BizException("该活动不是领券活动");
        int ph = phase(a);
        if (ph == 0) throw new BizException("活动尚未开始");
        if (ph == 2) throw new BizException("活动已结束");
        int limit = a.getPerLimit() == null ? 1 : a.getPerLimit();
        if (claimed(a, memberId) >= limit) throw new BizException("每人限领 " + limit + " 张，您已领过");
        GdMemberCoupon c = couponBizService.issue(a.getCouponTemplateId(), memberId, CouponBizService.SOURCE_ACTIVITY);
        activityMapper.update(null, new LambdaUpdateWrapper<GdActivity>().eq(GdActivity::getId, activityId).setSql("joined_count = IFNULL(joined_count,0) + 1"));
        return c;
    }

    /* ===================== 拼团开卡 ===================== */

    public GdGroupTeam team(Long id) {
        GdGroupTeam t = teamMapper.selectById(id);
        if (t == null) throw new BizException("拼团不存在");
        return t;
    }

    private List<GdCardOrder> paidOrders(Long teamId) {
        return orderMapper.selectList(new LambdaQueryWrapper<GdCardOrder>().eq(GdCardOrder::getTeamId, teamId).in(GdCardOrder::getPayStatus, 1, 3).orderByAsc(GdCardOrder::getPayTime));
    }

    /** 进行中的团（可直接参团） */
    public List<GdGroupTeam> openTeams(Long activityId) {
        List<GdGroupTeam> l = teamMapper.selectList(new LambdaQueryWrapper<GdGroupTeam>().eq(GdGroupTeam::getActivityId, activityId).eq(GdGroupTeam::getStatus, G_OPEN)
                .gt(GdGroupTeam::getJoinedCount, 0).gt(GdGroupTeam::getExpireTime, LocalDateTime.now()).orderByDesc(GdGroupTeam::getJoinedCount).orderByAsc(GdGroupTeam::getExpireTime).last("limit 10"));
        fillTeams(l, true);
        return l;
    }

    public void fillTeams(List<GdGroupTeam> l) { fillTeams(l, false); }

    public void fillTeams(List<GdGroupTeam> l, boolean publicMask) {
        Set<Long> mids = new HashSet<>();
        Map<Long, List<GdCardOrder>> orders = new HashMap<>();
        for (GdGroupTeam t : l) { List<GdCardOrder> os = paidOrders(t.getId()); orders.put(t.getId(), os); os.forEach(o -> mids.add(o.getMemberId())); mids.add(t.getLeaderId()); }
        Map<Long, GdMember> mem = mids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        Map<Long, String> act = new HashMap<>();
        for (GdGroupTeam t : l) {
            GdMember ld = mem.get(t.getLeaderId());
            t.setLeaderName(ld == null ? "-" : ld.getNickname());
            act.computeIfAbsent(t.getActivityId(), k -> { GdActivity a = activityMapper.selectById(k); return a == null ? "-" : a.getName(); });
            t.setActivityName(act.get(t.getActivityId()));
            List<Map<String, Object>> ms = new ArrayList<>();
            for (GdCardOrder o : orders.get(t.getId())) {
                GdMember m = mem.get(o.getMemberId());
                boolean hideRec = publicMask && m != null && PrivacyService.hidden(m.getPrivacyFlags(), PrivacyService.RECORDS);
                String ono = o.getOrderNo();
                String maskedNo = (publicMask && ono != null && ono.length() > 4) ? ("****" + ono.substring(ono.length() - 4)) : ono;
                Map<String, Object> x = new LinkedHashMap<>();
                x.put("memberId", o.getMemberId()); x.put("nickname", m == null ? "-" : m.getNickname());
                x.put("rankLevel", (m == null || hideRec) ? null : m.getRankLevel());
                x.put("leader", o.getMemberId().equals(t.getLeaderId())); x.put("payTime", o.getPayTime());
                x.put("orderNo", maskedNo); x.put("payStatus", o.getPayStatus());
                ms.add(x);
            }
            t.setMembers(ms);
        }
    }

    private void checkGroupActivity(GdActivity a) {
        if (a.getActivityType() != T_ACTIVITY_GROUP) throw new BizException("该活动不是拼团活动");
        int ph = phase(a);
        if (ph == 0) throw new BizException("活动尚未开始");
        if (ph == 2) throw new BizException("活动已结束");
    }

    private void checkNotInOpenTeam(Long activityId, Long memberId) {
        List<Long> openIds = teamMapper.selectList(new LambdaQueryWrapper<GdGroupTeam>().select(GdGroupTeam::getId).eq(GdGroupTeam::getActivityId, activityId).eq(GdGroupTeam::getStatus, G_OPEN))
                .stream().map(GdGroupTeam::getId).toList();
        if (!openIds.isEmpty() && orderMapper.selectCount(new LambdaQueryWrapper<GdCardOrder>().in(GdCardOrder::getTeamId, openIds)
                .eq(GdCardOrder::getMemberId, memberId).eq(GdCardOrder::getPayStatus, 1)) > 0)
            throw new BizException("您已有一个进行中的拼团，成团或结束后再参加");
    }

    private GdCardOrder groupOrder(GdActivity a, GdGroupTeam t, Long memberId, Long baseId) {
        GdCardOrder o = cardBizService.createOrder(memberId, a.getCardTypeId(), baseId);
        GdCardOrder u = new GdCardOrder();
        u.setId(o.getId()); u.setAmount(a.getGroupPrice()); u.setActivityId(a.getId()); u.setTeamId(t.getId());
        u.setRemark("拼团【" + a.getName() + "】团号 " + t.getTeamNo());
        orderMapper.updateById(u);
        return orderMapper.selectById(o.getId());
    }

    /** 发起拼团：创建团与团长订单，团长支付后团才对外可见 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> start(Long activityId, Long memberId, Long baseId) {
        GdActivity a = activity(activityId);
        checkGroupActivity(a);
        checkNotInOpenTeam(activityId, memberId);
        GdGroupTeam t = new GdGroupTeam();
        t.setTeamNo("T" + System.currentTimeMillis() % 1000000000L + String.format("%02d", new Random().nextInt(100)));
        t.setActivityId(activityId); t.setLeaderId(memberId); t.setGroupSize(a.getGroupSize()); t.setJoinedCount(0); t.setStatus(G_OPEN);
        LocalDateTime exp = LocalDateTime.now().plusHours(a.getGroupHours() == null ? 24 : a.getGroupHours());
        t.setExpireTime(a.getEndTime() != null && exp.isAfter(a.getEndTime()) ? a.getEndTime() : exp);
        teamMapper.insert(t);
        GdCardOrder o = groupOrder(a, t, memberId, baseId);
        return Map.of("teamId", t.getId(), "order", o);
    }

    /** 参团 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> join(Long teamId, Long memberId, Long baseId) {
        GdGroupTeam t = team(teamId);
        GdActivity a = activity(t.getActivityId());
        checkGroupActivity(a);
        if (t.getStatus() != G_OPEN || t.getExpireTime().isBefore(LocalDateTime.now())) throw new BizException("该团已结束，可以自己发起一个");
        if (t.getJoinedCount() >= t.getGroupSize()) throw new BizException("该团已满");
        if (t.getJoinedCount() == 0) throw new BizException("团长尚未完成支付");
        checkNotInOpenTeam(a.getId(), memberId);
        GdCardOrder o = groupOrder(a, t, memberId, baseId);
        return Map.of("teamId", t.getId(), "order", o);
    }

    /** 拼团订单支付成功（由 CardBizService.paySuccess 在同一事务内调用）：占位，满员即成团发卡 */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberCard onPaid(GdCardOrder o) {
        GdGroupTeam t = team(o.getTeamId());
        int n = teamMapper.update(null, new LambdaUpdateWrapper<GdGroupTeam>().eq(GdGroupTeam::getId, t.getId()).eq(GdGroupTeam::getStatus, G_OPEN)
                .gt(GdGroupTeam::getExpireTime, LocalDateTime.now()).apply("joined_count < group_size").setSql("joined_count = joined_count + 1"));
        if (n == 0) throw new BizException("该团已满或已结束，本次未扣款，请重新参团或发起新团");
        GdGroupTeam after = team(t.getId());
        GdActivity a = activityMapper.selectById(t.getActivityId());
        if (after.getJoinedCount() < after.getGroupSize()) {
            notifyService.send(o.getMemberId(), NotifyService.TYPE_ACTIVITY, "拼团支付成功", "【" + a.getName() + "】还差 " + (after.getGroupSize() - after.getJoinedCount())
                    + " 人成团，快分享给牌友吧；" + after.getExpireTime().toLocalDate() + " " + after.getExpireTime().toLocalTime().withNano(0) + " 前未成团将自动退款", t.getId(), true);
            return null;
        }
        GdGroupTeam u = new GdGroupTeam(); u.setId(t.getId()); u.setStatus(G_SUCCESS); u.setSuccessTime(LocalDateTime.now());
        teamMapper.updateById(u);
        activityMapper.update(null, new LambdaUpdateWrapper<GdActivity>().eq(GdActivity::getId, a.getId()).setSql("joined_count = IFNULL(joined_count,0) + " + after.getGroupSize()));
        GdMemberCard mine = null;
        for (GdCardOrder po : orderMapper.selectList(new LambdaQueryWrapper<GdCardOrder>().eq(GdCardOrder::getTeamId, t.getId()).eq(GdCardOrder::getPayStatus, 1))) {
            GdMemberCard c = cardBizService.issueCard(po);
            notifyService.send(po.getMemberId(), NotifyService.TYPE_ACTIVITY, "拼团成功", "【" + a.getName() + "】已成团，会员卡已发放到“会员中心”", t.getId(), true);
            if (po.getId().equals(o.getId())) mine = c;
        }
        return mine;
    }

    /** 到期未成团：已付款订单退款（模拟），未付款订单关闭 */
    @Transactional(rollbackFor = Exception.class)
    public int expireTeams() {
        List<GdGroupTeam> l = teamMapper.selectList(new LambdaQueryWrapper<GdGroupTeam>().eq(GdGroupTeam::getStatus, G_OPEN).lt(GdGroupTeam::getExpireTime, LocalDateTime.now()));
        for (GdGroupTeam t : l) {
            int n = teamMapper.update(null, new LambdaUpdateWrapper<GdGroupTeam>().eq(GdGroupTeam::getId, t.getId()).eq(GdGroupTeam::getStatus, G_OPEN).set(GdGroupTeam::getStatus, G_FAILED));
            if (n == 0) continue;
            GdActivity a = activityMapper.selectById(t.getActivityId());
            for (GdCardOrder o : orderMapper.selectList(new LambdaQueryWrapper<GdCardOrder>().eq(GdCardOrder::getTeamId, t.getId()).in(GdCardOrder::getPayStatus, 0, 1))) {
                boolean paid = o.getPayStatus() == 1;
                orderMapper.update(null, new LambdaUpdateWrapper<GdCardOrder>().eq(GdCardOrder::getId, o.getId())
                        .set(GdCardOrder::getPayStatus, paid ? 3 : 2).set(GdCardOrder::getRemark, (o.getRemark() == null ? "" : o.getRemark() + "；") + (paid ? "未成团，已原路退款" : "未成团，订单关闭")));
                if (paid && Integer.valueOf(BalanceService.CH_BALANCE).equals(o.getPayChannel()))
                    balanceService.change(o.getMemberId(), o.getAmount(), BalanceService.T_RETURN, o.getOrderNo(), "拼团未成团退回：" + o.getCardName());
                if (paid) paymentCenter.recordRefund("P" + o.getOrderNo(), "拼团到期未成团自动退款");
                if (paid) notifyService.send(o.getMemberId(), NotifyService.TYPE_ACTIVITY, "拼团未成功", "【" + (a == null ? "拼团" : a.getName()) + "】到期未成团，已支付的 ¥" + o.getAmount() + " 已原路退回", t.getId(), true);
            }
        }
        return l.size();
    }

    /** 我参与的拼团 */
    public List<GdGroupTeam> myTeams(Long memberId) {
        List<Long> ids = orderMapper.selectList(new LambdaQueryWrapper<GdCardOrder>().select(GdCardOrder::getTeamId).eq(GdCardOrder::getMemberId, memberId)
                .isNotNull(GdCardOrder::getTeamId).in(GdCardOrder::getPayStatus, 1, 3)).stream().map(GdCardOrder::getTeamId).distinct().toList();
        if (ids.isEmpty()) return new ArrayList<>();
        List<GdGroupTeam> l = teamMapper.selectList(new LambdaQueryWrapper<GdGroupTeam>().in(GdGroupTeam::getId, ids).orderByDesc(GdGroupTeam::getId));
        fillTeams(l);
        return l;
    }

    /** 营销看板：拼团与限时券统计 */
    public Map<String, Object> stats() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("teams", teamMapper.selectCount(null));
        r.put("teamsSuccess", teamMapper.selectCount(new LambdaQueryWrapper<GdGroupTeam>().eq(GdGroupTeam::getStatus, G_SUCCESS)));
        r.put("teamsOpen", teamMapper.selectCount(new LambdaQueryWrapper<GdGroupTeam>().eq(GdGroupTeam::getStatus, G_OPEN).gt(GdGroupTeam::getJoinedCount, 0)));
        r.put("groupPaid", orderMapper.selectCount(new LambdaQueryWrapper<GdCardOrder>().isNotNull(GdCardOrder::getTeamId).in(GdCardOrder::getPayStatus, 1, 3)));
        r.put("couponClaimed", couponMapper.selectCount(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getSource, CouponBizService.SOURCE_ACTIVITY)));
        r.put("beanExchanged", couponMapper.selectCount(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getSource, CouponBizService.SOURCE_BEAN)));
        return r;
    }
}
