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

/** 陪打师：资料维护、入驻审核、定级 */
@RestController
@RequestMapping("/api/admin/gd/coach")
@RequiredArgsConstructor
public class CoachController extends BaseCrudController<GdCoachService, GdCoach> {
    @Override public String permPrefix() { return "gd:coach"; }
    @Override public String moduleName() { return "陪打师"; }
    private final NameHelper nameHelper;
    private final CoachService coachService;
    private final ComplianceService complianceService;

    @Data public static class AuditBody { private Boolean pass; private Integer level; private String remark; }

    @Override
    protected void fill(List<GdCoach> l) {
        nameHelper.members(l, GdCoach::getMemberId, GdCoach::setMemberName);
        coachService.fill(l);
    }

    @Override
    protected void beforeSave(GdCoach c, boolean isAdd) {
        complianceService.check(c.getName(), c.getIntro(), c.getTalents(), c.getHonors());
        if (c.getMemberId() == null) throw new BizException("请选择对应会员");
        GdCoach exist = coachService.byMember(c.getMemberId());
        if (exist != null && !exist.getId().equals(c.getId())) throw new BizException("该会员已是陪打师");
        if (c.getWeekdays() != null || c.getTimeStart() != null) {
            if (c.getWeekdays() == null || c.getTimeStart() == null || c.getTimeEnd() == null) throw new BizException("请完整填写可预约星期和时段");
            CoachService.validateSchedule(c.getWeekdays(), c.getTimeStart(), c.getTimeEnd());
        }
        if (c.getLevel() != null) coachService.level(c.getLevel());
        if (isAdd) {
            if (c.getStatus() == null) c.setStatus(CoachService.C_ACTIVE);
            if (c.getApplyLevel() == null) c.setApplyLevel(c.getLevel());
            if (c.getRating() == null) c.setRating(new java.math.BigDecimal("5.0"));
            if (c.getRatingCount() == null) c.setRatingCount(0);
            if (c.getOrderCount() == null) c.setOrderCount(0);
        }
        if (c.getStatus() != null && (c.getStatus() == CoachService.C_ACTIVE || c.getStatus() == CoachService.C_PAUSED) && c.getLevel() == null && (isAdd || service.getById(c.getId()).getLevel() == null))
            throw new BizException("接单状态的陪打师需要设置等级");
    }

    @PutMapping("/audit/{id}")
    @Perm("@:audit")
    @Log(title = "陪打师审核", type = Log.BizType.AUDIT)
    public R<Void> audit(@PathVariable Long id, @RequestBody AuditBody b) {
        boolean pass = Boolean.TRUE.equals(b.getPass());
        if (!pass && (b.getRemark() == null || b.getRemark().isBlank())) throw new BizException("驳回时请填写原因");
        coachService.audit(id, pass, b.getLevel(), b.getRemark());
        return R.okMsg(pass ? "已通过" : "已驳回");
    }
}
