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

/** 约局报名记录 */
@RestController
@RequestMapping("/api/admin/gd/matchMember")
@RequiredArgsConstructor
public class MatchMemberController extends BaseCrudController<GdMatchMemberService, GdMatchMember> {
    @Override public String permPrefix() { return "gd:matchMember"; }
    @Override public String moduleName() { return "约局报名记录"; }
    private final NameHelper nameHelper;
    private final GdMatchService matchService;

    @Override
    protected void fill(List<GdMatchMember> list) {
        nameHelper.members(list, GdMatchMember::getMemberId, GdMatchMember::setMemberName);
        Set<Long> ids = new HashSet<>();
        list.forEach(x -> ids.add(x.getMatchId()));
        if (ids.isEmpty()) return;
        Map<Long, String> m = new HashMap<>();
        matchService.listByIds(ids).forEach(x -> m.put(x.getId(), x.getTitle()));
        list.forEach(x -> x.setMatchTitle(m.get(x.getMatchId())));
    }
}
