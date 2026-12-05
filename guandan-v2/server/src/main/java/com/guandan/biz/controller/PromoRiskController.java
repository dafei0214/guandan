package com.guandan.biz.controller;

import com.guandan.biz.entity.GdPromoRisk;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 推广风控命中记录 */
@RestController
@RequestMapping("/api/admin/gd/promoRisk")
@RequiredArgsConstructor
public class PromoRiskController extends BaseCrudController<GdPromoRiskService, GdPromoRisk> {
    @Override public String permPrefix() { return "gd:promoRisk"; }
    @Override public String moduleName() { return "推广风控记录"; }

    private final NameHelper nameHelper;

    @Override
    protected void fill(List<GdPromoRisk> list) {
        nameHelper.members(list, GdPromoRisk::getMemberId, GdPromoRisk::setMemberName);
    }

    @PostMapping("/{id}/handle")
    @Perm("gd:promoRisk:edit")
    @Log(title = "推广风控处置", type = Log.BizType.UPDATE)
    public R<Void> handle(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        GdPromoRisk rk = service.getById(id);
        if (rk == null) throw new BizException("记录不存在");
        int handled = body.get("handled") instanceof Number n ? n.intValue() : 2;
        rk.setHandled(handled);
        rk.setRemark(body.get("remark") == null ? null : String.valueOf(body.get("remark")));
        service.updateById(rk);
        return R.okMsg("处置完成");
    }
}
