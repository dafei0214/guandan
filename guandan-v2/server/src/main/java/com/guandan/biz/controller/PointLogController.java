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

/** 积分流水 */
@RestController
@RequestMapping("/api/admin/gd/pointLog")
@RequiredArgsConstructor
public class PointLogController extends BaseCrudController<GdPointLogService, GdPointLog> {
    @Override public String permPrefix() { return "gd:pointLog"; }
    @Override public String moduleName() { return "积分流水"; }
    private final NameHelper nameHelper;
    @Override
    protected void fill(List<GdPointLog> list) { nameHelper.members(list, GdPointLog::getMemberId, GdPointLog::setMemberName); }
}
