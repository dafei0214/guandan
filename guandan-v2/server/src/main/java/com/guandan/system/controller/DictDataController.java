package com.guandan.system.controller;

import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.SysDictData;
import com.guandan.system.service.DictService;
import com.guandan.system.service.SysDictDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin/system/dict/data")
@RequiredArgsConstructor
public class DictDataController extends BaseCrudController<SysDictDataService, SysDictData> {
    private final DictService dictService;

    @Override public String permPrefix() { return "system:dict"; }
    @Override public String moduleName() { return "字典数据"; }

    @Override
    protected void beforeSave(SysDictData d, boolean isAdd) {
        if (d.getStatus() == null) d.setStatus(0);
        if (d.getSort() == null) d.setSort(0);
        if (d.getDictType() != null) dictService.evict(d.getDictType());
        else if (d.getId() != null) { SysDictData o = service.getById(d.getId()); if (o != null) dictService.evict(o.getDictType()); }
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        service.listByIds(ids).forEach(d -> dictService.evict(d.getDictType()));
    }
}
