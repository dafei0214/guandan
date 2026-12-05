package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/** 陪打收费标准：初级 / 中级 / 高级 / 专业级 */
@RestController
@RequestMapping("/api/admin/gd/coachLevel")
@RequiredArgsConstructor
public class CoachLevelController extends BaseCrudController<GdCoachLevelService, GdCoachLevel> {
    @Override public String permPrefix() { return "gd:coachLevel"; }
    @Override public String moduleName() { return "陪打收费标准"; }
    private final GdCoachService coachService;

    @Override
    protected void fill(List<GdCoachLevel> l) {
        for (GdCoachLevel x : l) x.setCoachCount(coachService.count(new LambdaQueryWrapper<GdCoach>().eq(GdCoach::getLevel, x.getLevel()).in(GdCoach::getStatus, CoachService.C_ACTIVE, CoachService.C_PAUSED)));
    }

    @Override
    protected void beforeSave(GdCoachLevel e, boolean isAdd) {
        if (e.getLevel() == null || e.getLevel() < 1) throw new BizException("请选择等级");
        if (e.getPriceHour() == null || e.getPriceHour().signum() <= 0) throw new BizException("每小时价格需大于 0");
        if (e.getMinHours() != null && e.getMaxHours() != null && e.getMinHours() > e.getMaxHours()) throw new BizException("起订小时不能大于单次最多小时");
        if (e.getCommissionRate() != null && (e.getCommissionRate().signum() < 0 || e.getCommissionRate().compareTo(BigDecimal.valueOf(100)) > 0)) throw new BizException("服务费比例需在 0-100 之间");
        long dup = service.count(new LambdaQueryWrapper<GdCoachLevel>().eq(GdCoachLevel::getLevel, e.getLevel()).ne(e.getId() != null, GdCoachLevel::getId, e.getId()));
        if (dup > 0) throw new BizException("该等级的收费标准已存在");
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        for (GdCoachLevel x : service.listByIds(ids))
            if (coachService.count(new LambdaQueryWrapper<GdCoach>().eq(GdCoach::getLevel, x.getLevel())) > 0) throw new BizException("【" + x.getName() + "】下还有陪打师，不能删除，可改为停用");
    }
}
