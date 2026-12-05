package com.guandan.biz.controller;

import com.guandan.biz.service.PromoBizService;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 推广报表（转化漏斗、代理/城市/渠道排行、掼豆发放成本） */
@RestController
@RequestMapping("/api/admin/gd/promoReport")
@RequiredArgsConstructor
public class PromoReportController {
    private final PromoBizService promoBizService;

    @GetMapping("/summary")
    @Perm("gd:promoReport:list")
    public R<Map<String, Object>> summary() {
        return R.ok(promoBizService.report());
    }
}
