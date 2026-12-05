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
        return String.format("约局结束 %d 场（信用加分 %d 人次），赛事开赛 %d 场、结束 %d 场，课程结课 %d 门", a, e, b, c, d);
    }

    /** 会员卡/优惠券过期、超时未支付订单关闭 */
    public String expire() {
        LocalDateTime now = LocalDateTime.now();
        int a = cardMapper.update(null, new LambdaUpdateWrapper<GdMemberCard>().eq(GdMemberCard::getStatus, 0).lt(GdMemberCard::getExpireTime, now).set(GdMemberCard::getStatus, 2));
        int b = couponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getStatus, 0).lt(GdMemberCoupon::getExpireTime, now).set(GdMemberCoupon::getStatus, 2));
        int c = orderMapper.update(null, new LambdaUpdateWrapper<GdCardOrder>().eq(GdCardOrder::getPayStatus, 0).lt(GdCardOrder::getCreateTime, now.minusMinutes(30)).set(GdCardOrder::getPayStatus, 2));
        int d = bookingService.expire();
        return String.format("过期会员卡 %d 张，过期优惠券 %d 张，关闭超时订单 %d 笔，过期未到店预约 %d 个", a, b, c, d);
    }
}
