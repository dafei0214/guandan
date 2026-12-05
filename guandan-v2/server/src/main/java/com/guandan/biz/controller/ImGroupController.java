package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.GdImConv;
import com.guandan.biz.entity.GdImGroup;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** PC 后台：IM 多人群组管理 */
@RestController
@RequestMapping("/api/admin/gd/imGroup")
@RequiredArgsConstructor
public class ImGroupController extends BaseCrudController<GdImGroupService, GdImGroup> {
    @Override public String permPrefix() { return "gd:imGroup"; }
    @Override public String moduleName() { return "群组管理"; }
    private final NameHelper nameHelper;
    private final GdImConvService convService;

    @Override
    protected void fill(List<GdImGroup> list) {
        if (list == null || list.isEmpty()) return;
        nameHelper.members(list, GdImGroup::getOwnerId, GdImGroup::setOwnerName);
    }

    @PostMapping("/{id}/mute-all")
    @Perm("gd:imGroup:edit")
    @Log(title = "群组管理·全员禁言切换", type = Log.BizType.UPDATE)
    public R<Void> muteAll(@PathVariable Long id, @RequestParam boolean on) {
        service.update(new LambdaUpdateWrapper<GdImGroup>().eq(GdImGroup::getId, id).set(GdImGroup::getMuteAll, on ? 1 : 0));
        return R.okMsg(on ? "已开启全员禁言" : "已关闭全员禁言");
    }

    @PostMapping("/{id}/dismiss")
    @Perm("gd:imGroup:edit")
    @Log(title = "群组管理·解散群组", type = Log.BizType.DELETE)
    public R<Void> dismiss(@PathVariable Long id) {
        GdImGroup g = service.getById(id);
        if (g != null) {
            service.update(new LambdaUpdateWrapper<GdImGroup>().eq(GdImGroup::getId, id).set(GdImGroup::getStatus, 1));
            if (g.getConvId() != null) {
                convService.update(new LambdaUpdateWrapper<GdImConv>().eq(GdImConv::getId, g.getConvId()).set(GdImConv::getStatus, 1));
            }
        }
        return R.okMsg("群组已解散");
    }
}
