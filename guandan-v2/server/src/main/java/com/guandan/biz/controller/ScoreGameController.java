package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 日常记分（只读，可删除） */
@RestController
@RequestMapping("/api/admin/gd/scoreGame")
@RequiredArgsConstructor
public class ScoreGameController extends BaseCrudController<GdScoreGameService, GdScoreGame> {
    @Override public String permPrefix() { return "gd:scoreGame"; }
    @Override public String moduleName() { return "日常记分"; }
    private final NameHelper nameHelper;
    private final GdScoreRoundService roundService;

    @Override protected void fill(List<GdScoreGame> l) { nameHelper.members(l, GdScoreGame::getMemberId, GdScoreGame::setMemberName); }
    @Override protected void beforeSave(GdScoreGame e, boolean isAdd) { throw new BizException("记分由会员在 H5 记录，后台不支持修改"); }
    @Override protected void beforeDelete(List<Long> ids) { roundService.remove(new LambdaQueryWrapper<GdScoreRound>().in(GdScoreRound::getGameId, ids)); }

    @GetMapping("/rounds/{id}")
    @Perm("@:query")
    public R<List<GdScoreRound>> rounds(@PathVariable Long id) {
        return R.ok(roundService.list(new LambdaQueryWrapper<GdScoreRound>().eq(GdScoreRound::getGameId, id).orderByAsc(GdScoreRound::getRoundNo)));
    }
}
