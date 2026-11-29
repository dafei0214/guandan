package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.SysConfig;
import com.guandan.system.service.ConfigService;
import com.guandan.system.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/system/config")
@RequiredArgsConstructor
public class ConfigController extends BaseCrudController<SysConfigService, SysConfig> {
    private final ConfigService configService;

    @Override public String permPrefix() { return "system:config"; }
    @Override public String moduleName() { return "参数配置"; }

    @Override
    protected void beforeSave(SysConfig c, boolean isAdd) {
        if (c.getConfigKey() != null && service.count(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, c.getConfigKey())
                .ne(c.getId() != null, SysConfig::getId, c.getId())) > 0) throw new BizException("参数键名已存在");
        if (c.getConfigType() == null && isAdd) c.setConfigType(0);
        if (!isAdd) {
            SysConfig old = service.getById(c.getId());
            if (old != null) {
                configService.evict(old.getConfigKey());
                if (old.getConfigType() != null && old.getConfigType() == 1) c.setConfigKey(old.getConfigKey());
            }
        }
    }

    @Override
    protected void afterSave(SysConfig c, boolean isAdd) { if (c.getConfigKey() != null) configService.evict(c.getConfigKey()); }

    @Override
    protected void beforeDelete(List<Long> ids) {
        for (SysConfig c : service.listByIds(ids)) {
            if (c.getConfigType() != null && c.getConfigType() == 1) throw new BizException("内置参数【" + c.getConfigName() + "】不能删除");
            configService.evict(c.getConfigKey());
        }
    }

    @DeleteMapping("/refreshCache")
    @Perm("@:edit")
    @Log(title = "参数配置", type = Log.BizType.CLEAN)
    public R<Void> refresh() { configService.evictAll(); return R.okMsg("参数缓存已刷新"); }
}
