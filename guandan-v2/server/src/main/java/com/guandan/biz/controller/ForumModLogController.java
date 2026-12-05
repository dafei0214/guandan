package com.guandan.biz.controller;

import com.guandan.biz.entity.GdForumModLog;
import com.guandan.biz.entity.GdForumZone;
import com.guandan.biz.service.GdForumModLogService;
import com.guandan.biz.service.GdForumZoneService;
import com.guandan.biz.service.NameHelper;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;
import java.util.stream.Collectors;

/** PC 后台：版主治理审计与用户举报日志（只读防篡改） */
@RestController
@RequestMapping("/api/admin/gd/forumModLog")
@RequiredArgsConstructor
public class ForumModLogController extends BaseCrudController<GdForumModLogService, GdForumModLog> {
    @Override public String permPrefix() { return "gd:forumModLog"; }
    @Override public String moduleName() { return "版主审计日志"; }
    @Override protected boolean readOnly() { return true; }

    private final GdForumZoneService zoneService;
    private final NameHelper nameHelper;

    @Override
    protected void fill(List<GdForumModLog> list) {
        if (list == null || list.isEmpty()) return;
        Map<Long, String> zm = zoneService.list().stream()
                .collect(Collectors.toMap(GdForumZone::getId, GdForumZone::getName, (a, b) -> a));
        List<GdForumModLog> memberOps = list.stream().filter(x -> !"admin".equals(x.getOperatorType())).toList();
        if (!memberOps.isEmpty()) nameHelper.members(memberOps, GdForumModLog::getOperatorId, GdForumModLog::setOperatorName);
        for (GdForumModLog l : list) {
            l.setZoneName(zm.getOrDefault(l.getZoneId(), "全站"));
            if ("admin".equals(l.getOperatorType())) l.setOperatorName("管理员#" + l.getOperatorId());
        }
    }
}
