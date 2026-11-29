package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 轮播图 */
@RestController
@RequestMapping("/api/admin/gd/banner")
@RequiredArgsConstructor
public class BannerController extends BaseCrudController<GdBannerService, GdBanner> {
    @Override public String permPrefix() { return "gd:banner"; }
    @Override public String moduleName() { return "轮播图"; }
    @Override
    protected void beforeSave(GdBanner b, boolean isAdd) {
        if (isAdd) { if (b.getStatus() == null) b.setStatus(0); if (b.getSort() == null) b.setSort(0); if (b.getLinkType() == null) b.setLinkType(0); }
    }
}
