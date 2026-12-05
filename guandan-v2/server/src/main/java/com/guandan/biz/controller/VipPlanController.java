package com.guandan.biz.controller;

import com.guandan.biz.entity.GdVipPlan;
import com.guandan.biz.service.GdVipPlanService;
import com.guandan.framework.crud.BaseCrudController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** PC 后台：五档平台年费会员方案（BP 表 5） */
@RestController
@RequestMapping("/api/admin/gd/vipPlan")
public class VipPlanController extends BaseCrudController<GdVipPlanService, GdVipPlan> {
    @Override public String permPrefix() { return "gd:vipPlan"; }
    @Override public String moduleName() { return "平台会员档位"; }
}
