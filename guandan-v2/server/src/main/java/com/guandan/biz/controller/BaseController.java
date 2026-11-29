package com.guandan.biz.controller;

import com.guandan.biz.entity.GdBase;
import com.guandan.biz.service.GdBaseService;
import com.guandan.biz.service.NameHelper;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/** 基地管理（官方录入名称、地址、经纬度） */
@RestController
@RequestMapping("/api/admin/gd/base")
@RequiredArgsConstructor
public class BaseController extends BaseCrudController<GdBaseService, GdBase> {
    private final NameHelper nameHelper;
    @Override public String permPrefix() { return "gd:base"; }
    @Override protected String scopeColumn() { return "id"; }
    @Override public String moduleName() { return "基地信息"; }
    @Override protected Set<String> templateExclude() { return Set.of("source"); }

    @Override
    protected void fill(List<GdBase> list) { nameHelper.members(list, GdBase::getOwnerId, GdBase::setOwnerName); }

    @Override
    protected void beforeSave(GdBase b, boolean isAdd) {
        if (isAdd && (b.getName() == null || b.getName().isBlank())) throw new BizException("基地名称不能为空");
        if (b.getLongitude() != null && (b.getLongitude().abs().compareTo(new BigDecimal(180)) > 0)) throw new BizException("经度范围 -180~180");
        if (b.getLatitude() != null && (b.getLatitude().abs().compareTo(new BigDecimal(90)) > 0)) throw new BizException("纬度范围 -90~90");
        if (isAdd) {
            if (b.getStatus() == null) b.setStatus(0);
            if (b.getRecommend() == null) b.setRecommend(0);
            if (b.getSource() == null) b.setSource(0);
            if (b.getSort() == null) b.setSort(0);
        }
    }
}
