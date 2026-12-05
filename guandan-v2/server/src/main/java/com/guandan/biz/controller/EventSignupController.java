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

/** 赛事报名 */
@RestController
@RequestMapping("/api/admin/gd/eventSignup")
@RequiredArgsConstructor
public class EventSignupController extends BaseCrudController<GdEventSignupService, GdEventSignup> {
    @Override public String permPrefix() { return "gd:eventSignup"; }
    @Override public String moduleName() { return "赛事报名"; }
    private final NameHelper nameHelper;
    private final GdEventService eventService;

    @Override
    protected void fill(List<GdEventSignup> list) {
        nameHelper.members(list, GdEventSignup::getMemberId, GdEventSignup::setMemberName);
        nameHelper.members(list, GdEventSignup::getPartnerId, GdEventSignup::setPartnerName);
        Map<Long, String> m = new HashMap<>();
        Set<Long> ids = new HashSet<>(); list.forEach(x -> ids.add(x.getEventId()));
        if (!ids.isEmpty()) eventService.listByIds(ids).forEach(x -> m.put(x.getId(), x.getName()));
        list.forEach(x -> x.setEventName(m.get(x.getEventId())));
    }

    @Override
    protected void beforeSave(GdEventSignup s, boolean isAdd) {
        if (!isAdd) return;
        if (service.count(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, s.getEventId())
                .eq(GdEventSignup::getMemberId, s.getMemberId()).eq(GdEventSignup::getStatus, 0)) > 0) throw new BizException("该会员已报名此赛事");
        if (s.getStatus() == null) s.setStatus(0);
    }

    @Override
    protected void afterSave(GdEventSignup s, boolean isAdd) { refresh(s.getEventId() != null ? s.getEventId() : service.getById(s.getId()).getEventId()); }

    @Override
    protected void beforeDelete(List<Long> ids) {
        List<GdEventSignup> l = service.listByIds(ids);
        service.removeByIds(ids);
        l.stream().map(GdEventSignup::getEventId).distinct().forEach(this::refresh);
    }

    private void refresh(Long eventId) {
        long n = service.count(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, eventId).eq(GdEventSignup::getStatus, 0));
        GdEvent e = new GdEvent(); e.setId(eventId); e.setSignupCount((int) n); eventService.updateById(e);
    }
}
