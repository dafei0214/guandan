package com.guandan.biz.controller;

import com.guandan.biz.entity.GdOrgMember;
import com.guandan.biz.service.*;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 俱乐部/门店组织成员管理 */
@RestController
@RequestMapping("/api/admin/gd/orgMember")
@RequiredArgsConstructor
public class OrgMemberController extends BaseCrudController<GdOrgMemberService, GdOrgMember> {
    @Override public String permPrefix() { return "gd:orgMember"; }
    @Override public String moduleName() { return "组织成员"; }
    private final NameHelper nameHelper;
    private final V25BizService v25;

    @Override
    protected void fill(List<GdOrgMember> list) {
        nameHelper.members(list, GdOrgMember::getMemberId, GdOrgMember::setMemberName);
        Map<Long, String> om = v25.orgNameMap(list.stream().map(GdOrgMember::getOrgId).toList());
        list.forEach(x -> x.setOrgName(om.get(x.getOrgId())));
    }
}
