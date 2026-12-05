package com.guandan.job.task;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/** 业务任务：状态自动流转、过期处理 */
@Component("gdTask")
@RequiredArgsConstructor
public class GdTask {
    private final GdMatchMapper matchMapper;
    private final GdEventMapper eventMapper;
    private final GdCourseMapper courseMapper;
    private final GdMemberCardMapper cardMapper;
    private final GdMemberCouponMapper couponMapper;
    private final GdCardOrderMapper orderMapper;
    private final com.guandan.biz.service.CreditService creditService;
    private final com.guandan.biz.service.BookingService bookingService;
    private final com.guandan.biz.service.BeanService beanService;
    private final com.guandan.biz.service.GroupBuyService groupBuyService;
    private final com.guandan.biz.service.V25BizService v25BizService;
    private final GdMatchMemberMapper mmMapper;
    private final com.guandan.biz.service.NotifyService notifyService;
    private final com.guandan.system.service.ConfigService configService;
    private final com.guandan.biz.service.LikeService likeService;
    private final com.guandan.biz.service.MerchantService merchantService;
    private final com.guandan.biz.mapper.GdRechargeOrderMapper rechargeMapper;
    private final com.guandan.biz.mapper.GdGoodsOrderMapper goodsOrderMapper;
    private final com.guandan.biz.service.CoachService coachService;
    private final com.guandan.biz.service.ShopService shopService;
    private final com.guandan.biz.service.PromoBizService promoBizService;
    private final com.guandan.biz.service.ThreeLedgerOpsService threeLedgerOpsService;

    /** 约局/赛事/课程状态刷新 */
    public String refreshStatus() {
        LocalDateTime now = LocalDateTime.now();
        java.util.List<GdMatch> fullEnded = matchMapper.selectList(new LambdaQueryWrapper<GdMatch>().eq(GdMatch::getStatus, 1)
                .apply("DATE_ADD(start_time, INTERVAL IFNULL(duration,3) HOUR) < {0}", now));
        int a = matchMapper.update(null, new LambdaUpdateWrapper<GdMatch>().in(GdMatch::getStatus, 0, 1)
                .apply("DATE_ADD(start_time, INTERVAL IFNULL(duration,3) HOUR) < {0}", now).set(GdMatch::getStatus, 2));
        int b = eventMapper.update(null, new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getStatus, 0).le(GdEvent::getStartTime, now).set(GdEvent::getStatus, 1));
        int c = eventMapper.update(null, new LambdaUpdateWrapper<GdEvent>().in(GdEvent::getStatus, 0, 1).le(GdEvent::getEndTime, now).apply("IFNULL(current_round, 0) = 0").set(GdEvent::getStatus, 2));
        int d = courseMapper.update(null, new LambdaUpdateWrapper<GdCourse>().in(GdCourse::getStatus, 0, 1)
                .apply("DATE_ADD(start_time, INTERVAL IFNULL(hours,2) HOUR) < {0}", now).set(GdCourse::getStatus, 2));
        int e = creditService.settleCompleted(fullEnded);
        for (GdMatch m : fullEnded)
            for (GdMatchMember mm : mmMapper.selectList(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, m.getId()).eq(GdMatchMember::getStatus, 0)))
                if (!Integer.valueOf(2).equals(mm.getAttend())) beanService.complete(mm.getMemberId(), "MATCH", m.getId(), m.getTitle());
        return String.format("约局结束 %d 场（信用加分 %d 人次），赛事开赛 %d 场、结束 %d 场，课程结课 %d 门", a, e, b, c, d);
    }

    /** 会员卡/优惠券过期、超时未支付订单关闭 */
    public String expire() {
        LocalDateTime now = LocalDateTime.now();
        int a = cardMapper.update(null, new LambdaUpdateWrapper<GdMemberCard>().eq(GdMemberCard::getStatus, 0).lt(GdMemberCard::getExpireTime, now).set(GdMemberCard::getStatus, 2));
        int b = couponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getStatus, 0).lt(GdMemberCoupon::getExpireTime, now).set(GdMemberCoupon::getStatus, 2));
        int c = orderMapper.update(null, new LambdaUpdateWrapper<GdCardOrder>().eq(GdCardOrder::getPayStatus, 0).lt(GdCardOrder::getCreateTime, now.minusMinutes(30)).set(GdCardOrder::getPayStatus, 2));
        int d = bookingService.expire();
        int g = groupBuyService.expireTeams();
        int l = likeService.expire();
        int r = rechargeMapper.update(null, new LambdaUpdateWrapper<com.guandan.biz.entity.GdRechargeOrder>().eq(com.guandan.biz.entity.GdRechargeOrder::getPayStatus, 0)
                .lt(com.guandan.biz.entity.GdRechargeOrder::getCreateTime, now.minusMinutes(30)).set(com.guandan.biz.entity.GdRechargeOrder::getPayStatus, 2));
        int o = goodsOrderMapper.update(null, new LambdaUpdateWrapper<com.guandan.biz.entity.GdGoodsOrder>().eq(com.guandan.biz.entity.GdGoodsOrder::getPayStatus, 0)
                .lt(com.guandan.biz.entity.GdGoodsOrder::getCreateTime, now.minusMinutes(30)).set(com.guandan.biz.entity.GdGoodsOrder::getPayStatus, 2));
        int p = v25BizService.closeExpiredPayOrders();
        int k = coachService.expire();
        int s = shopService.expire();
        return String.format("过期会员卡 %d 张，过期优惠券 %d 张，关闭超时订单 %d 笔，过期未到店预约 %d 个，未成团退款 %d 个团，过期集赞 %d 个，关闭超时充值/商品订单 %d 笔，超时赛事支付单 %d 笔，陪打预约自动处理 %d 笔，商城订单自动处理 %d 笔", a, b, c, d, g, l, r + o, p, k, s);
    }

    /** 推广奖励入账：将满锁定期且未退款的待入账掼豆自动发放到会员账户 */
    public String settlePromo() {
        int n = promoBizService.settleDueRewards();
        return "推广掼豆入账 " + n + " 笔";
    }

    /** 商家月度结算：按上月已核销的商品订单生成结算单 */
    public String settle() {
        int n = merchantService.settle(null);
        return "生成结算单 " + n + " 张";
    }

    /** 会员卡续费提醒：剩余次数不足、即将到期各提醒一次（站内消息 + 订阅消息） */
    public String remind() {
        int times = (int) configService.getLong("gd.card.remindTimes", 2), days = (int) configService.getLong("gd.card.remindDays", 7);
        LocalDateTime now = LocalDateTime.now();
        int low = 0, exp = 0;
        for (GdMemberCard c : cardMapper.selectList(new LambdaQueryWrapper<GdMemberCard>().eq(GdMemberCard::getStatus, 0)
                .and(w -> w.ne(GdMemberCard::getUnlimitedFlag, 1).or().isNull(GdMemberCard::getUnlimitedFlag))
                .le(GdMemberCard::getRemainTimes, times).gt(GdMemberCard::getRemainTimes, 0).and(w -> w.eq(GdMemberCard::getRemindLow, 0).or().isNull(GdMemberCard::getRemindLow)))) {
            notifyService.send(c.getMemberId(), com.guandan.biz.service.NotifyService.TYPE_SYSTEM, "会员卡次数即将用完",
                    "【" + c.getCardName() + "】仅剩 " + c.getRemainTimes() + " 次，续费后可继续在本基地免费畅玩。", c.getId(), true);
            GdMemberCard u = new GdMemberCard(); u.setId(c.getId()); u.setRemindLow(1); cardMapper.updateById(u); low++;
        }
        for (GdMemberCard c : cardMapper.selectList(new LambdaQueryWrapper<GdMemberCard>().eq(GdMemberCard::getStatus, 0)
                .gt(GdMemberCard::getExpireTime, now).le(GdMemberCard::getExpireTime, now.plusDays(days)).and(w -> w.eq(GdMemberCard::getRemindExpire, 0).or().isNull(GdMemberCard::getRemindExpire)))) {
            String remainDesc = Integer.valueOf(1).equals(c.getUnlimitedFlag()) ? "不限次（自带茶）" : ("剩余 " + c.getRemainTimes() + " 次");
            notifyService.send(c.getMemberId(), com.guandan.biz.service.NotifyService.TYPE_SYSTEM, "会员卡即将到期",
                    "【" + c.getCardName() + "】将于 " + c.getExpireTime().toLocalDate() + " 到期（" + remainDesc + "），请及时续费。", c.getId(), true);
            GdMemberCard u = new GdMemberCard(); u.setId(c.getId()); u.setRemindExpire(1); cardMapper.updateById(u); exp++;
        }
        return String.format("次数不足提醒 %d 张，到期提醒 %d 张", low, exp);
    }

    /** v3.2 三套账每日凌晨对账（核对昨日业务应收/支付实收/钱包银票流水） */
    public String dailyReconcile() {
        GdDailyReconcile r = threeLedgerOpsService.runYesterdayReconcile("job-0205");
        return String.format("对账日期 %s，订单 %d 笔，差异率 %s%%，状态：%s",
                r.getBizDate(), r.getOrderCount(), r.getDiffRatePct(), Integer.valueOf(1).equals(r.getStatus()) ? "告警" : "一致");
    }

    /** v3.2 约局未成局自动取消与赛后 24h 复盘推送 */
    public String matchLifecycle() {
        java.util.Map<String, Integer> m = threeLedgerOpsService.processMatchAutoCancelAndRecap();
        return String.format("自动取消未成局 %d 场，推送24h复盘 %d 场",
                m.getOrDefault("autoCanceled", 0), m.getOrDefault("recapSent", 0));
    }
}
