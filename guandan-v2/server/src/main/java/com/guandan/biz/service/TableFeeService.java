package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** 台费计费：基地向到店会员收取的牌桌使用费（按小时或按局），与牌友之间的输赢无关 */
@Service
@RequiredArgsConstructor
public class TableFeeService {
    public static final int F_NONE = 0, F_UNPAID = 1, F_PAID = 2, F_OFFLINE = 3, F_FREE = 4;
    public static final int MODE_HOUR = 1, MODE_GAME = 2;
    private final GdTableBookingMapper bookingMapper;
    private final GdBaseTableMapper tableMapper;
    private final GdBaseMapper baseMapper;
    private final BalanceService balanceService;
    private final NotifyService notifyService;
    private final PaymentCenterService paymentCenter;

    public GdTableBooking booking(Long id) {
        GdTableBooking b = bookingMapper.selectById(id);
        if (b == null) throw new BizException("预约不存在");
        return b;
    }

    /** 单价：按小时取牌桌台费，按局取基地按局价 */
    public BigDecimal unitPrice(GdTableBooking b, int mode) {
        if (mode == MODE_GAME) {
            GdBase base = baseMapper.selectById(b.getBaseId());
            return base == null ? null : base.getGamePrice();
        }
        GdBaseTable t = tableMapper.selectById(b.getTableId());
        return t == null ? null : t.getPrice();
    }

    /**
     * 结算台费。action：1 生成待支付（会员在 H5 支付）/ 3 线下已收 / 4 免收。
     * baseId 不为空时校验预约属于该基地（老板端）。
     */
    @Transactional(rollbackFor = Exception.class)
    public GdTableBooking settle(Long bookingId, Long baseId, Integer mode, BigDecimal qty, int action, String operator) {
        GdTableBooking b = booking(bookingId);
        if (baseId != null && !b.getBaseId().equals(baseId)) throw new BizException(403, "不是本基地的预约");
        if (b.getStatus() != BookingService.CHECKED_IN) throw new BizException("会员到店签到后才能结算台费");
        int fs = b.getFeeStatus() == null ? F_NONE : b.getFeeStatus();
        if (fs != F_NONE && fs != F_UNPAID) throw new BizException("该预约台费已结清");
        if (action != F_UNPAID && action != F_OFFLINE && action != F_FREE) throw new BizException("结算方式有误");
        if (mode == null) { GdBase base = baseMapper.selectById(b.getBaseId()); mode = base == null || base.getFeeMode() == null ? MODE_HOUR : base.getFeeMode(); }
        BigDecimal amount = BigDecimal.ZERO;
        if (action != F_FREE) {
            if (qty == null || qty.signum() <= 0) throw new BizException(mode == MODE_GAME ? "请填写局数" : "请填写小时数");
            BigDecimal price = unitPrice(b, mode);
            if (price == null || price.signum() <= 0) throw new BizException(mode == MODE_GAME ? "基地未设置按局台费" : "该牌桌未设置每小时台费");
            amount = price.multiply(qty).setScale(2, RoundingMode.HALF_UP);
        }
        LambdaUpdateWrapper<GdTableBooking> uw = new LambdaUpdateWrapper<GdTableBooking>().eq(GdTableBooking::getId, bookingId).in(GdTableBooking::getFeeStatus, F_NONE, F_UNPAID)
                .set(GdTableBooking::getFeeMode, mode).set(GdTableBooking::getFeeQty, qty).set(GdTableBooking::getFeeAmount, amount).set(GdTableBooking::getFeeStatus, action);
        if (action != F_UNPAID) uw.set(GdTableBooking::getFeeTime, LocalDateTime.now()).set(GdTableBooking::getFeeChannel, action == F_OFFLINE ? BalanceService.CH_OFFLINE : null);
        if (bookingMapper.update(null, uw) == 0) throw new BizException("该预约台费已结清");
        if (action == F_OFFLINE && amount.signum() > 0) {
            paymentCenter.recordPaid("PT" + b.getBookingNo(), PaymentCenterService.BIZ_TABLE_FEE, b.getId(),
                    "牌桌台费（线下）：" + b.getBookingNo(), b.getMemberId(), amount, BigDecimal.ZERO, amount,
                    null, BalanceService.CH_OFFLINE, "OFF_" + b.getBookingNo(), true, true);
        }
        if (action == F_UNPAID) notifyService.send(b.getMemberId(), NotifyService.TYPE_SYSTEM, "台费待支付",
                "牌桌预约 " + b.getBookingNo() + " 台费 ¥" + BalanceService.money(amount) + "（" + qty.stripTrailingZeros().toPlainString() + (mode == MODE_GAME ? " 局" : " 小时") + "），请在“我的牌桌预约”中支付", b.getId(), true);
        return booking(bookingId);
    }

    /** 会员支付台费：channel 1 模拟支付 / 4 余额 */
    @Transactional(rollbackFor = Exception.class)
    public GdTableBooking pay(Long bookingId, Long memberId, int channel) {
        GdTableBooking b = booking(bookingId);
        if (!b.getMemberId().equals(memberId)) throw new BizException("预约不存在");
        if (!Integer.valueOf(F_UNPAID).equals(b.getFeeStatus())) throw new BizException("没有待支付的台费");
        if (channel == BalanceService.CH_BALANCE) {
            GdBase base = baseMapper.selectById(b.getBaseId());
            balanceService.pay(memberId, b.getFeeAmount(), BalanceService.T_TABLE, b.getBookingNo(), "台费：" + (base == null ? "" : base.getName()) + " " + b.getFeeQty().stripTrailingZeros().toPlainString() + (Integer.valueOf(MODE_GAME).equals(b.getFeeMode()) ? " 局" : " 小时"));
        }
        int n = bookingMapper.update(null, new LambdaUpdateWrapper<GdTableBooking>().eq(GdTableBooking::getId, bookingId).eq(GdTableBooking::getFeeStatus, F_UNPAID)
                .set(GdTableBooking::getFeeStatus, F_PAID).set(GdTableBooking::getFeeChannel, channel).set(GdTableBooking::getFeeTime, LocalDateTime.now()));
        if (n == 0) throw new BizException("台费已支付");
        paymentCenter.recordPaid("PT" + b.getBookingNo(), PaymentCenterService.BIZ_TABLE_FEE, b.getId(),
                "牌桌台费：" + b.getBookingNo(), memberId, b.getFeeAmount(), BigDecimal.ZERO, b.getFeeAmount(),
                null, channel, (channel == BalanceService.CH_BALANCE ? "BAL_" : "MOCK_") + b.getBookingNo(), false, true);
        return booking(bookingId);
    }

    /** 老板端：本基地近 3 天已到店的预约（含台费状态） */
    public List<GdTableBooking> recent(Long baseId) {
        return bookingMapper.selectList(new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getBaseId, baseId).eq(GdTableBooking::getStatus, BookingService.CHECKED_IN)
                .ge(GdTableBooking::getBookDate, LocalDate.now().minusDays(3)).orderByAsc(GdTableBooking::getFeeStatus).orderByDesc(GdTableBooking::getStartTime));
    }
}
