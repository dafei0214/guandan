package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/** 牌桌预约 */
@RestController
@RequestMapping("/api/admin/gd/tableBooking")
@RequiredArgsConstructor
public class TableBookingController extends BaseCrudController<GdTableBookingService, GdTableBooking> {
    @Override public String permPrefix() { return "gd:tableBooking"; }
    @Override public String moduleName() { return "牌桌预约"; }
    private final NameHelper nameHelper;
    private final BookingService bookingService;
    private final GdMatchService matchService;

    @Override protected String scopeColumn() { return "base_id"; }

    @Override
    protected void fill(List<GdTableBooking> list) {
        nameHelper.bases(list, GdTableBooking::getBaseId, GdTableBooking::setBaseName);
        nameHelper.members(list, GdTableBooking::getMemberId, GdTableBooking::setMemberName);
        bookingService.fillTable(list);
        Set<Long> ids = new HashSet<>();
        list.forEach(x -> { if (x.getMatchId() != null) ids.add(x.getMatchId()); });
        Map<Long, String> t = new HashMap<>();
        if (!ids.isEmpty()) matchService.listByIds(ids).forEach(m -> t.put(m.getId(), m.getTitle()));
        list.forEach(x -> x.setMatchTitle(t.get(x.getMatchId())));
    }

    /** 代客预约 */
    @Override
    @PostMapping
    @Perm("@:add")
    @Log(title = "牌桌预约·代客预约", type = Log.BizType.INSERT)
    public R<GdTableBooking> add(@RequestBody GdTableBooking b) {
        Long scope = SecurityUtils.scopeBaseId();
        Long baseId = scope != null ? scope : b.getBaseId();
        if (baseId == null) throw new BizException("请选择基地");
        return R.ok("预约成功", bookingService.book(b.getMemberId(), baseId, b.getTableId(), b.getBookDate(), b.getSlot(), null, b.getPeople(), b.getRemark(), true));
    }

    @Override
    protected void beforeSave(GdTableBooking e, boolean isAdd) {
        // 仅允许修改备注与人数，状态请通过签到/取消操作变更
        e.setStatus(null); e.setBaseId(null); e.setTableId(null); e.setMemberId(null); e.setBookDate(null); e.setSlot(null);
        e.setStartTime(null); e.setEndTime(null); e.setMatchId(null); e.setBookingNo(null);
    }

    /** 某基地某日占用情况（后台代客预约时选择牌桌） */
    @GetMapping("/availability")
    @Perm("@:list")
    public R<Map<String, Object>> availability(@RequestParam Long baseId, @RequestParam String date) {
        Long scope = SecurityUtils.scopeBaseId();
        return R.ok(bookingService.availability(scope != null ? scope : baseId, LocalDate.parse(date), null));
    }

    @PutMapping("/checkin/{id}")
    @Perm("@:checkin")
    @Log(title = "牌桌预约·到店签到", type = Log.BizType.UPDATE)
    public R<Void> checkin(@PathVariable Long id) {
        checkScope(service.getById(id));
        bookingService.checkIn(id, null, null, null, SecurityUtils.get().getNickname() + "（后台）");
        return R.okMsg("已签到");
    }

    @PutMapping("/cancel/{id}")
    @Perm("@:cancel")
    @Log(title = "牌桌预约·取消", type = Log.BizType.UPDATE)
    public R<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String reason) {
        checkScope(service.getById(id));
        bookingService.cancel(id, null, reason);
        return R.okMsg("已取消并通知会员");
    }

    @lombok.Data public static class FeeBody { private Integer mode; private java.math.BigDecimal qty; private Integer action; }
    private final TableFeeService tableFeeService;

    /** 台费结算：生成待支付 / 线下已收 / 免收 */
    @PutMapping("/fee/{id}")
    @Perm("@:fee")
    @Log(title = "牌桌预约·台费结算", type = Log.BizType.UPDATE)
    public R<GdTableBooking> fee(@PathVariable Long id, @RequestBody FeeBody b) {
        checkScope(service.getById(id));
        return R.ok("已结算", tableFeeService.settle(id, null, b.getMode(), b.getQty(), b.getAction() == null ? 1 : b.getAction(), SecurityUtils.get().getNickname()));
    }
}
