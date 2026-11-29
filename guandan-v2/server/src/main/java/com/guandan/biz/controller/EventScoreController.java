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

/** 成绩积分录入 */
@RestController
@RequestMapping("/api/admin/gd/eventScore")
@RequiredArgsConstructor
public class EventScoreController extends BaseCrudController<GdEventScoreService, GdEventScore> {
    @Override public String permPrefix() { return "gd:eventScore"; }
    @Override public String moduleName() { return "成绩积分录入"; }
    private final NameHelper nameHelper;
    private final GdEventService eventService;
    private final MemberBizService memberBizService;
    private final GdMemberService memberService;

    @Override
    protected void fill(List<GdEventScore> list) {
        nameHelper.members(list, GdEventScore::getMemberId, GdEventScore::setMemberName);
        Map<Long, String> m = new HashMap<>();
        Set<Long> ids = new HashSet<>(); list.forEach(x -> ids.add(x.getEventId()));
        if (!ids.isEmpty()) eventService.listByIds(ids).forEach(x -> m.put(x.getId(), x.getName()));
        list.forEach(x -> x.setEventName(m.get(x.getEventId())));
    }

    @Override
    protected void beforeSave(GdEventScore s, boolean isAdd) {
        if (s.getPoints() == null) throw new BizException("请填写获得积分");
        if (isAdd) {
            if (eventService.getById(s.getEventId()) == null) throw new BizException("赛事不存在：" + s.getEventId());
            if (memberService.getById(s.getMemberId()) == null) throw new BizException("会员不存在：" + s.getMemberId());
            if (service.count(new LambdaQueryWrapper<GdEventScore>().eq(GdEventScore::getEventId, s.getEventId()).eq(GdEventScore::getMemberId, s.getMemberId())) > 0)
                throw new BizException("该会员在此赛事已有成绩，请直接修改");
        } else {
            GdEventScore old = service.getById(s.getId());
            int diff = s.getPoints() - old.getPoints();
            if (diff != 0) memberBizService.addPoints(old.getMemberId(), diff, MemberBizService.POINT_EVENT, old.getEventId(), "赛事成绩修正");
            s.setMemberId(null);
            s.setEventId(null);
        }
    }

    @Override
    protected void afterSave(GdEventScore s, boolean isAdd) {
        if (!isAdd) return;
        GdEvent e = eventService.getById(s.getEventId());
        memberBizService.addPoints(s.getMemberId(), s.getPoints(), MemberBizService.POINT_EVENT, s.getEventId(),
                "【" + e.getName() + "】第 " + (s.getRanking() == null ? "-" : s.getRanking()) + " 名");
        GdMember m = memberService.getById(s.getMemberId());
        GdMember u = new GdMember(); u.setId(m.getId()); u.setMatchCount((m.getMatchCount() == null ? 0 : m.getMatchCount()) + 1);
        memberService.updateById(u);
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        for (GdEventScore s : service.listByIds(ids))
            memberBizService.addPoints(s.getMemberId(), -s.getPoints(), MemberBizService.POINT_REVERT, s.getEventId(), "删除赛事成绩，积分回退");
    }
}
