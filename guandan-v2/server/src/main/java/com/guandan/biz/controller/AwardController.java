package com.guandan.biz.controller;

import com.guandan.biz.entity.GdAward;
import com.guandan.biz.entity.GdEvent;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** 赛事颁奖与电子证书管理 */
@RestController
@RequestMapping("/api/admin/gd/award")
@RequiredArgsConstructor
public class AwardController extends BaseCrudController<GdAwardService, GdAward> {
    @Override public String permPrefix() { return "gd:award"; }
    @Override public String moduleName() { return "赛事颁奖证书"; }
    private final NameHelper nameHelper;
    private final GdEventService eventService;
    private final V25BizService v25;

    @Override
    protected void fill(List<GdAward> list) {
        nameHelper.members(list, GdAward::getMemberId, GdAward::setMemberName);
        Set<Long> eids = list.stream().map(GdAward::getEventId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (!eids.isEmpty()) {
            Map<Long, String> em = eventService.listByIds(eids).stream().collect(Collectors.toMap(GdEvent::getId, GdEvent::getName));
            list.forEach(a -> a.setEventName(em.get(a.getEventId())));
        }
    }

    @Override
    protected void beforeSave(GdAward a, boolean isAdd) {
        if (isAdd) {
            if (a.getCertNo() == null || a.getCertNo().isBlank()) {
                a.setCertNo("CERT-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + "-" + String.format("%04d", new Random().nextInt(9000) + 1000));
            }
            if (a.getIssueTime() == null) a.setIssueTime(LocalDateTime.now());
        }
    }

    @PostMapping("/auto/{eventId}")
    @Perm("gd:award:add")
    @Log(title = "赛事颁奖·按榜单自动发奖", type = Log.BizType.INSERT)
    public R<Integer> autoAward(@PathVariable Long eventId) {
        int n = v25.autoGenerateAwards(eventId, SecurityUtils.get().getNickname());
        return R.ok(n == 0 ? "该赛事前八强证书均已颁发，无需重复生成" : ("成功自动颁发 " + n + " 份电子荣誉证书"), n);
    }
}
