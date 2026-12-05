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
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 商家工作台：入驻申请、商品管理、核销订单、结算 */
@RestController
@RequestMapping("/api/app/merchant")
@RequiredArgsConstructor
public class AppMerchantController {
    private final MerchantService merchantService;
    private final GdMemberService memberService;

    @Data public static class CodeBody { private String code; }

    @GetMapping("/workbench")
    public R<Map<String, Object>> workbench() { return R.ok(merchantService.workbench(SecurityUtils.userId())); }

    @PostMapping("/apply")
    public R<GdMerchant> apply(@RequestBody GdMerchant m) { return R.ok("已提交，平台审核后会通知你", merchantService.apply(SecurityUtils.userId(), m)); }

    @PostMapping("/goods")
    public R<GdMerchantGoods> saveGoods(@RequestBody GdMerchantGoods g) { return R.ok("已提交审核", merchantService.saveGoods(SecurityUtils.userId(), g)); }

    @PostMapping("/goods/{id}/status")
    public R<Void> status(@PathVariable Long id, @RequestParam int status) {
        merchantService.toggleGoods(SecurityUtils.userId(), id, status == 0 ? 0 : 1);
        return R.okMsg(status == 0 ? "已上架" : "已下架");
    }

    @PostMapping("/lookup")
    public R<GdGoodsOrder> lookup(@RequestBody CodeBody b) {
        GdMerchant m = merchantService.myActive(SecurityUtils.userId());
        return R.ok(merchantService.byCode(b.getCode(), m.getId()));
    }

    @PostMapping("/verify")
    public R<GdGoodsOrder> verify(@RequestBody CodeBody b) {
        GdMerchant m = merchantService.myActive(SecurityUtils.userId());
        GdMember me = memberService.getById(SecurityUtils.userId());
        return R.ok("核销成功", merchantService.verify(b.getCode(), m.getId(), (me == null ? "" : me.getNickname()) + "（" + m.getName() + "）"));
    }
}
