package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 拼团记录（只读） */
@RestController
@RequestMapping("/api/admin/gd/groupTeam")
@RequiredArgsConstructor
public class GroupTeamController extends BaseCrudController<GdGroupTeamService, GdGroupTeam> {
    @Override public String permPrefix() { return "gd:groupTeam"; }
    @Override public String moduleName() { return "拼团记录"; }
    private final GroupBuyService groupBuyService;

    @Override
    protected void fill(List<GdGroupTeam> list) { groupBuyService.fillTeams(list); }

    @Override
    protected void beforeSave(GdGroupTeam e, boolean isAdd) { throw new BizException("拼团由会员在 H5 发起，后台仅可查看"); }

    @Override
    protected void beforeDelete(List<Long> ids) { throw new BizException("拼团记录关联订单，不能删除"); }
}
