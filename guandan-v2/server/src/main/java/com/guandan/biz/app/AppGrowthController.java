package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 签到、掼豆任务与兑换 */
@RestController
@RequestMapping("/api/app/growth")
@RequiredArgsConstructor
public class AppGrowthController {
    private final BeanService beanService;
    private final GdBeanLogService logService;

    /** 任务中心首页：签到状态、今日任务、可兑换的券 */
    @GetMapping
    public R<Map<String, Object>> home() {
        Long uid = SecurityUtils.userId();
        Map<String, Object> r = new LinkedHashMap<>(beanService.signStatus(uid));
        r.put("tasks", beanService.tasks(uid));
        r.put("goods", beanService.goods());
        return R.ok(r);
    }

    @PostMapping("/sign")
    public R<Map<String, Object>> sign() {
        Map<String, Object> r = beanService.sign(SecurityUtils.userId());
        return R.ok("签到成功，掼豆 +" + r.get("beans") + (Boolean.TRUE.equals(r.get("bonus")) ? "（连续签到奖励）" : ""), r);
    }

    @GetMapping("/logs")
    public R<PageResult<GdBeanLog>> logs(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "15") long pageSize) {
        Page<GdBeanLog> p = logService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdBeanLog>().eq(GdBeanLog::getMemberId, SecurityUtils.userId()).orderByDesc(GdBeanLog::getId));
        return R.ok(PageResult.of(p));
    }

    @PostMapping("/exchange/{templateId}")
    public R<GdMemberCoupon> exchange(@PathVariable Long templateId) {
        GdMemberCoupon c = beanService.exchange(SecurityUtils.userId(), templateId);
        return R.ok("兑换成功，券已放入“我的优惠券”", c);
    }
}
