package com.guandan.biz.controller;

import com.guandan.biz.entity.GdEventResource;
import com.guandan.biz.service.GdEventResourceService;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 开幕式与现场投屏赛事资源库（国旗/国歌/誓词/竞赛规则/安全承诺书/二维码） */
@RestController
@RequestMapping("/api/admin/gd/eventResource")
public class EventResourceController extends BaseCrudController<GdEventResourceService, GdEventResource> {
    @Override public String permPrefix() { return "gd:eventResource"; }
    @Override public String moduleName() { return "开幕式赛事资源"; }

    @Override
    protected void beforeSave(GdEventResource r, boolean isAdd) {
        if (r.getName() == null || r.getName().isBlank()) throw new BizException("资源名称不能为空");
        if (r.getResType() == null) r.setResType(1);
        if (r.getBgTheme() == null || r.getBgTheme().isBlank()) r.setBgTheme("crimson");
        if (r.getSort() == null) r.setSort(0);
        if (r.getStatus() == null) r.setStatus(0);
    }
}
