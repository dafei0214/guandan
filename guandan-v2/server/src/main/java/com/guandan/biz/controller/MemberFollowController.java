package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/** 牌友关系（关注/互关）查询与解除 */
@RestController
@RequestMapping("/api/admin/gd/memberFollow")
@RequiredArgsConstructor
public class MemberFollowController extends BaseCrudController<GdMemberFollowService, GdMemberFollow> {
    @Override public String permPrefix() { return "gd:memberFollow"; }
    @Override public String moduleName() { return "牌友关系"; }
    private final NameHelper nameHelper;

    @Override
    protected void fill(List<GdMemberFollow> list) {
        nameHelper.members(list, GdMemberFollow::getMemberId, GdMemberFollow::setMemberName);
        nameHelper.members(list, GdMemberFollow::getFollowId, GdMemberFollow::setFollowName);
        if (list.isEmpty()) return;
        Set<Long> ids = list.stream().map(GdMemberFollow::getFollowId).collect(Collectors.toSet());
        Set<String> back = service.list(new LambdaQueryWrapper<GdMemberFollow>().in(GdMemberFollow::getMemberId, ids))
                .stream().map(x -> x.getMemberId() + ">" + x.getFollowId()).collect(Collectors.toSet());
        list.forEach(x -> x.setMutualText(back.contains(x.getFollowId() + ">" + x.getMemberId()) ? "是" : "否"));
    }

    @Override
    protected void beforeSave(GdMemberFollow e, boolean isAdd) { throw new BizException("关注关系由会员自行建立，后台仅支持查询和解除"); }
}
