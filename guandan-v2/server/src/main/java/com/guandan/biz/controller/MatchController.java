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

/** 约局管理 */
@RestController
@RequestMapping("/api/admin/gd/match")
@RequiredArgsConstructor
public class MatchController extends BaseCrudController<GdMatchService, GdMatch> {
    @Override public String permPrefix() { return "gd:match"; }
    @Override public String moduleName() { return "约局管理"; }
    private final NameHelper nameHelper;
    private final MatchBizService matchBizService;
    private final GdMemberService memberService;

    @Override
    protected void fill(List<GdMatch> list) {
        nameHelper.bases(list, GdMatch::getBaseId, GdMatch::setBaseName);
        nameHelper.members(list, GdMatch::getCreatorId, (m, n) -> m.setCreatorName(n == null ? "平台发起" : n));
        if (list.size() == 1) {
            List<Long> ids = matchBizService.players(list.get(0).getId());
            list.get(0).setPlayers(ids.isEmpty() ? new ArrayList<>() : memberService.listByIds(ids));
        }
    }

    @Override
    @PostMapping
    @Perm("@:add")
    @Log(title = "约局管理", type = Log.BizType.INSERT)
    public R<GdMatch> add(@RequestBody GdMatch m) { return R.ok(matchBizService.create(m, null)); }

    @Override
    protected void beforeSave(GdMatch m, boolean isAdd) {
        m.setJoinedCount(null);
        m.setCreatorId(null);
    }

    @PutMapping("/cancel/{id}")
    @Perm("@:edit")
    @Log(title = "约局管理", type = Log.BizType.UPDATE)
    public R<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String reason) {
        matchBizService.cancel(id, null, reason == null ? "平台取消" : reason);
        return R.okMsg("约局已取消，并已通知参与者");
    }
}
