package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 集赞记录（只读） */
@RestController
@RequestMapping("/api/admin/gd/likeTask")
@RequiredArgsConstructor
public class LikeTaskController extends BaseCrudController<GdLikeTaskService, GdLikeTask> {
    @Override public String permPrefix() { return "gd:likeTask"; }
    @Override public String moduleName() { return "集赞记录"; }
    private final LikeService likeService;

    @Override protected void fill(List<GdLikeTask> l) { likeService.fill(l, true); }
    @Override protected void beforeSave(GdLikeTask e, boolean isAdd) { throw new BizException("集赞记录不支持修改"); }
    @Override protected void beforeDelete(List<Long> ids) { throw new BizException("集赞记录不能删除"); }
}
