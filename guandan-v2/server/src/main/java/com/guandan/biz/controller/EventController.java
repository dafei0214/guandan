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

/** 赛事管理 */
@RestController
@RequestMapping("/api/admin/gd/event")
@RequiredArgsConstructor
public class EventController extends BaseCrudController<GdEventService, GdEvent> {
    @Override public String permPrefix() { return "gd:event"; }
    @Override public String moduleName() { return "赛事管理"; }
    private final NameHelper nameHelper;
    private final EventProService proService;

    @Override
    protected void fill(List<GdEvent> list) { nameHelper.bases(list, GdEvent::getBaseId, GdEvent::setBaseName); }

    @Override
    protected void beforeSave(GdEvent e, boolean isAdd) {
        if (e.getStartTime() != null && e.getEndTime() != null && e.getEndTime().isBefore(e.getStartTime())) throw new BizException("结束时间不能早于开始时间");
        if (e.getSignupEndTime() != null && e.getStartTime() != null && e.getSignupEndTime().isAfter(e.getStartTime())) throw new BizException("报名截止时间不能晚于开始时间");
        if (isAdd) { if (e.getStatus() == null) e.setStatus(0); if (e.getSignupCount() == null) e.setSignupCount(0); if (e.getMaxPlayers() == null) e.setMaxPlayers(64); if (e.getEventTag() == null) e.setEventTag(1); }
    }

    /** 一键复制赛事（含赛制规则与安全告知书） */
    @PostMapping("/{id}/copy")
    @Perm("gd:event:add")
    @Log(title = "赛事管理·复制比赛", type = Log.BizType.INSERT)
    public R<GdEvent> copy(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String name = body == null ? null : body.get("name");
        return R.ok("已复制生成新赛事", proService.copyEvent(id, name));
    }
}
