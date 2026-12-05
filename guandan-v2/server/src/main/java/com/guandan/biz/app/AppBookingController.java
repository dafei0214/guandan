package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/** 牌桌时段预约 */
@RestController
@RequestMapping("/api/app/booking")
@RequiredArgsConstructor
public class AppBookingController {
    private final BookingService bookingService;
    private final TableFeeService tableFeeService;
    private final GdTableBookingService service;
    private final NameHelper nameHelper;

    @Anonymous
    @GetMapping("/availability")
    public R<Map<String, Object>> availability(@RequestParam Long baseId, @RequestParam(required = false) String date) {
        LoginUser u = SecurityUtils.get();
        Long uid = u != null && LoginUser.TYPE_APP.equals(u.getUserType()) ? u.getUserId() : null;
        return R.ok(bookingService.availability(baseId, date == null || date.isBlank() ? LocalDate.now() : LocalDate.parse(date), uid));
    }

    @PostMapping
    public R<GdTableBooking> book(@RequestBody GdTableBooking b) {
        GdTableBooking k = bookingService.book(SecurityUtils.userId(), b.getBaseId(), b.getTableId(), b.getBookDate(), b.getSlot(), null, b.getPeople(), b.getRemark(), false);
        return R.ok("预约成功，到店出示核销码即可签到", k);
    }

    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String reason) {
        bookingService.cancel(id, SecurityUtils.userId(), reason);
        return R.okMsg("已取消预约");
    }

    /** status：空=全部，0 待到店，1 已到店，2 已取消，3 已过期 */
    @GetMapping("/my")
    public R<PageResult<GdTableBooking>> my(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                            @RequestParam(required = false) Integer status) {
        Page<GdTableBooking> p = service.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getMemberId, SecurityUtils.userId())
                .eq(status != null, GdTableBooking::getStatus, status).orderByAsc(GdTableBooking::getStatus).orderByDesc(GdTableBooking::getStartTime));
        nameHelper.bases(p.getRecords(), GdTableBooking::getBaseId, GdTableBooking::setBaseName);
        bookingService.fillTable(p.getRecords());
        return R.ok(PageResult.of(p));
    }

    /** 支付台费：channel 1 模拟支付 / 4 余额 */
    @PostMapping("/{id}/fee/pay")
    public R<GdTableBooking> payFee(@PathVariable Long id, @RequestParam(defaultValue = "1") int channel) {
        if (channel != BalanceService.CH_MOCK && channel != BalanceService.CH_BALANCE) throw new BizException("支付方式有误");
        return R.ok("台费已支付", tableFeeService.pay(id, SecurityUtils.userId(), channel));
    }
}
