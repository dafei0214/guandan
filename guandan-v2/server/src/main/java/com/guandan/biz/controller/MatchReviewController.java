package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 局后互评管理：查看、隐藏违规评价、删除 */
@RestController
@RequestMapping("/api/admin/gd/matchReview")
@RequiredArgsConstructor
public class MatchReviewController extends BaseCrudController<GdMatchReviewService, GdMatchReview> {
    @Override public String permPrefix() { return "gd:matchReview"; }
    @Override public String moduleName() { return "局后互评"; }
    private final NameHelper nameHelper;
    private final GdMatchService matchService;

    @Override
    protected void fill(List<GdMatchReview> list) {
        nameHelper.members(list, GdMatchReview::getReviewerId, GdMatchReview::setReviewerName);
        nameHelper.members(list, GdMatchReview::getTargetId, GdMatchReview::setTargetName);
        Set<Long> ids = new HashSet<>();
        list.forEach(x -> { if (x.getMatchId() != null) ids.add(x.getMatchId()); });
        Map<Long, String> t = new HashMap<>();
        if (!ids.isEmpty()) matchService.listByIds(ids).forEach(m -> t.put(m.getId(), m.getTitle()));
        list.forEach(x -> x.setMatchTitle(t.get(x.getMatchId())));
    }

    /** 后台只允许修改显示状态（隐藏违规评价）与内容（脱敏），不允许新增 */
    @Override
    protected void beforeSave(GdMatchReview e, boolean isAdd) {
        if (isAdd) throw new BizException("评价由会员在约局结束后提交，后台不能新增");
        e.setMatchId(null); e.setReviewerId(null); e.setTargetId(null);
        e.setPunctual(null); e.setManner(null); e.setSkill(null);
    }
}
