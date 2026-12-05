package com.guandan.system.controller;

import com.guandan.framework.crud.BaseCrudController;
import com.guandan.framework.storage.StorageService;
import com.guandan.system.entity.SysFile;
import com.guandan.system.service.SysFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 文件管理（MinIO 存储对象） */
@RestController
@RequestMapping("/api/admin/system/file")
@RequiredArgsConstructor
public class FileManageController extends BaseCrudController<SysFileService, SysFile> {
    private final StorageService storage;
    @Override public String permPrefix() { return "system:file"; }
    @Override public String moduleName() { return "文件管理"; }

    @Override
    protected void beforeSave(SysFile entity, boolean isAdd) {
        throw new com.guandan.common.exception.BizException(403, "请通过统一上传接口上传文件，禁止直接增改存储元数据");
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        service.listByIds(ids).forEach(f -> storage.remove(f.getObjectName()));
    }
}
