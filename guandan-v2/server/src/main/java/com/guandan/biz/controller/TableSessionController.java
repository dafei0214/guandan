package com.guandan.biz.controller;

import com.guandan.biz.entity.GdTableSession;
import com.guandan.biz.service.GdTableSessionService;
import com.guandan.biz.service.NameHelper;
import com.guandan.biz.service.VipAndStoreService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** PC 后台：门店实时开台点茶收银大盘（只读台账 + 基地数据域隔离） */
@RestController
@RequestMapping("/api/admin/gd/tableSession")
@RequiredArgsConstructor
public class TableSessionController extends BaseCrudController<GdTableSessionService, GdTableSession> {
    private final VipAndStoreService vipStore;
    private final NameHelper nameHelper;

    @Override public String permPrefix() { return "gd:tableSession"; }
    @Override public String moduleName() { return "门店开台会话"; }
    @Override protected String scopeColumn() { return "base_id"; }
    @Override protected boolean readOnly() { return true; }

    private void checkSessionScope(Long id) {
        GdTableSession s = service.getById(id);
        if (s == null) throw new BizException("开台记录不存在");
        checkScope(s);
    }

    @Override
    protected void fill(List<GdTableSession> list) {
        if (list == null || list.isEmpty()) return;
        nameHelper.bases(list, GdTableSession::getBaseId, GdTableSession::setBaseName);
        nameHelper.members(list, GdTableSession::getMemberId, GdTableSession::setMemberName);
    }

    @PostMapping("/{id}/extend")
    @Perm("@:edit")
    @Log(title = "门店开台续时", type = Log.BizType.UPDATE)
    public R<GdTableSession> extend(@PathVariable Long id, @RequestBody(required = false) Map<String, Integer> body) {
        checkSessionScope(id);
        int mins = body == null ? 60 : body.getOrDefault("addMinutes", 60);
        return R.ok("续时成功", vipStore.extendSession(id, mins, 0L, true));
    }

    @PostMapping("/{id}/settle")
    @Perm("@:settle")
    @Log(title = "门店开台结账", type = Log.BizType.UPDATE)
    public R<GdTableSession> settle(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        checkSessionScope(id);
        String pm = body == null ? "MOCK_WX" : body.getOrDefault("payMethod", "MOCK_WX");
        return R.ok("结账完成", vipStore.settleSession(id, pm, 0L, true));
    }

    @PostMapping("/{id}/cancel")
    @Perm("@:edit")
    @Log(title = "取消门店开台", type = Log.BizType.UPDATE)
    public R<GdTableSession> cancel(@PathVariable Long id) {
        checkSessionScope(id);
        return R.ok("已取消开台", vipStore.cancelSession(id, 0L, true));
    }
}
