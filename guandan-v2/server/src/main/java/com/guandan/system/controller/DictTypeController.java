package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.SysDictData;
import com.guandan.system.entity.SysDictType;
import com.guandan.system.service.DictService;
import com.guandan.system.service.SysDictDataService;
import com.guandan.system.service.SysDictTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/system/dict/type")
@RequiredArgsConstructor
public class DictTypeController extends BaseCrudController<SysDictTypeService, SysDictType> {
    private final SysDictDataService dataService;
    private final DictService dictService;

    @Override public String permPrefix() { return "system:dict"; }
    @Override public String moduleName() { return "字典类型"; }

    @Override
    protected void beforeSave(SysDictType t, boolean isAdd) {
        if (service.count(new LambdaQueryWrapper<SysDictType>().eq(SysDictType::getDictType, t.getDictType())
                .ne(t.getId() != null, SysDictType::getId, t.getId())) > 0) throw new BizException("字典类型已存在");
        if (!isAdd) {
            SysDictType old = service.getById(t.getId());
            if (old != null && t.getDictType() != null && !old.getDictType().equals(t.getDictType())) {
                dataService.update(new LambdaUpdateWrapper<SysDictData>().eq(SysDictData::getDictType, old.getDictType()).set(SysDictData::getDictType, t.getDictType()));
                dictService.evict(old.getDictType());
            }
        }
        if (t.getStatus() == null) t.setStatus(0);
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        for (SysDictType t : service.listByIds(ids)) {
            if (dataService.count(new LambdaQueryWrapper<SysDictData>().eq(SysDictData::getDictType, t.getDictType())) > 0)
                throw new BizException("字典【" + t.getDictName() + "】下存在数据，不能删除");
        }
    }

    @DeleteMapping("/refreshCache")
    @Perm("@:edit")
    @Log(title = "字典管理", type = Log.BizType.CLEAN)
    public R<Void> refresh() { dictService.evictAll(); return R.okMsg("字典缓存已刷新"); }
}
