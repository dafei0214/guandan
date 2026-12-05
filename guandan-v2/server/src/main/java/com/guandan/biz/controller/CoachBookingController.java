package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 陪打预约：查询、平台取消（全额退款） */
@RestController
@RequestMapping("/api/admin/gd/coachBooking")
@RequiredArgsConstructor
public class CoachBookingController extends BaseCrudController<GdCoachBookingService, GdCoachBooking> {
    @Override public String permPrefix() { return "gd:coachBooking"; }
    @Override public String moduleName() { return "陪打预约"; }
    private final CoachService coachService;

    @Data public static class ReasonBody { private String reason; }

    @Override protected void fill(List<GdCoachBooking> l) { coachService.fillBookings(l); }
    @Override protected void beforeSave(GdCoachBooking e, boolean isAdd) { throw new BizException("陪打预约由会员在 H5 下单，不支持后台新增或修改"); }
    @Override protected void beforeDelete(List<Long> ids) { throw new BizException("陪打预约不能删除"); }

    @PutMapping("/cancel/{id}")
    @Perm("@:cancel")
    @Log(title = "取消陪打预约", type = Log.BizType.UPDATE)
    public R<Void> cancel(@PathVariable Long id, @RequestBody ReasonBody b) {
        if (b.getReason() == null || b.getReason().isBlank()) throw new BizException("请填写取消原因");
        coachService.cancelByAdmin(id, b.getReason());
        return R.okMsg("已取消并全额退款");
    }
}
