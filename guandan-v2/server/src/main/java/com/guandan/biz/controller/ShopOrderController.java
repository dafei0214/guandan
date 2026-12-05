package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 供应商城：订单、发货、物流、退款 */
@RestController
@RequestMapping("/api/admin/gd/shopOrder")
@RequiredArgsConstructor
public class ShopOrderController extends BaseCrudController<GdShopOrderService, GdShopOrder> {
    @Override public String permPrefix() { return "gd:shopOrder"; }
    @Override public String moduleName() { return "商城订单"; }
    private final ShopService shopService;
    private final NameHelper nameHelper;

    @Data public static class ShipBody { private String expressCompany; private String expressNo; private String content; private String location; private String reason; }

    @Override protected void fill(List<GdShopOrder> l) {
        nameHelper.members(l, GdShopOrder::getMemberId, GdShopOrder::setMemberName);
        if (l.size() == 1) { GdShopOrder o = l.get(0); o.setItems(shopService.items(o.getId())); o.setLogistics(shopService.logistics(o.getId())); }
    }
    @Override protected void beforeSave(GdShopOrder e, boolean isAdd) { throw new BizException("商城订单由会员在 H5 下单，不支持后台新增或修改"); }
    @Override protected void beforeDelete(List<Long> ids) { throw new BizException("商城订单不能删除"); }

    @PutMapping("/ship/{id}")
    @Perm("@:ship")
    @Log(title = "商城订单发货", type = Log.BizType.UPDATE)
    public R<Void> ship(@PathVariable Long id, @RequestBody ShipBody b) {
        shopService.ship(id, b.getExpressCompany(), b.getExpressNo(), SecurityUtils.get().getNickname());
        return R.okMsg("已发货");
    }

    @PutMapping("/express/{id}")
    @Perm("@:ship")
    @Log(title = "修改物流信息", type = Log.BizType.UPDATE)
    public R<Void> express(@PathVariable Long id, @RequestBody ShipBody b) {
        if (b.getExpressCompany() == null || b.getExpressNo() == null) throw new BizException("请填写快递公司和单号");
        shopService.updateExpress(id, b.getExpressCompany(), b.getExpressNo());
        return R.okMsg("已更新");
    }

    @PostMapping("/trace/{id}")
    @Perm("@:ship")
    @Log(title = "添加物流轨迹", type = Log.BizType.UPDATE)
    public R<Void> trace(@PathVariable Long id, @RequestBody ShipBody b) {
        if (b.getContent() == null || b.getContent().isBlank()) throw new BizException("请填写物流动态");
        GdShopOrder o = service.getById(id);
        if (o == null || o.getStatus() != ShopService.S_SHIPPED) throw new BizException("只有已发货的订单可以添加物流动态");
        shopService.trace(id, b.getContent().trim(), b.getLocation());
        return R.okMsg("已添加");
    }

    @PutMapping("/receive/{id}")
    @Perm("@:ship")
    @Log(title = "代确认收货", type = Log.BizType.UPDATE)
    public R<Void> receive(@PathVariable Long id) { shopService.receive(id, null); return R.okMsg("已确认收货"); }

    @PutMapping("/refund/{id}")
    @Perm("@:refund")
    @Log(title = "商城订单退款", type = Log.BizType.UPDATE)
    public R<Void> refund(@PathVariable Long id, @RequestBody ShipBody b) {
        if (b.getReason() == null || b.getReason().isBlank()) throw new BizException("请填写退款原因");
        shopService.adminRefund(id, b.getReason());
        return R.okMsg("已退款");
    }
}
