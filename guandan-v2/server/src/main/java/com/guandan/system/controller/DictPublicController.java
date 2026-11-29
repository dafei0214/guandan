package com.guandan.system.controller;

import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.system.entity.SysDictData;
import com.guandan.system.service.ConfigService;
import com.guandan.system.service.DictService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 字典/公开参数读取（PC 与 H5 共用，无需权限） */
@RestController
@RequestMapping("/api/common")
@RequiredArgsConstructor
public class DictPublicController {
    private static final Set<String> PUBLIC_CONFIG = Set.of("sys.app.name", "sys.login.captcha", "gd.compliance.notice", "gd.invite.rule", "sys.index.theme");
    private final DictService dictService;
    private final ConfigService configService;

    @Anonymous
    @GetMapping("/dict")
    public R<Map<String, List<SysDictData>>> dict(@RequestParam String types) {
        return R.ok(dictService.getByTypes(Arrays.asList(types.split(","))));
    }

    @Anonymous
    @GetMapping("/config/{key}")
    public R<String> config(@PathVariable String key) {
        if (!PUBLIC_CONFIG.contains(key)) return R.ok(null);
        return R.ok(configService.get(key, null));
    }
}
