package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 日常记分：只记级数与胜负 */
@RestController
@RequestMapping("/api/app/score")
@RequiredArgsConstructor
public class AppScoreController {
    private final ScoreService scoreService;

    @Data public static class RoundBody { private String side; private Integer result; }

    @GetMapping
    public R<List<GdScoreGame>> list() { return R.ok(scoreService.my(SecurityUtils.userId())); }

    @PostMapping
    public R<GdScoreGame> create(@RequestBody GdScoreGame g) { return R.ok(scoreService.create(SecurityUtils.userId(), g)); }

    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) { return R.ok(scoreService.detail(id, SecurityUtils.userId())); }

    @PostMapping("/{id}/round")
    public R<Map<String, Object>> round(@PathVariable Long id, @RequestBody RoundBody b) { return R.ok(scoreService.addRound(id, SecurityUtils.userId(), b.getSide(), b.getResult())); }

    @PostMapping("/{id}/undo")
    public R<Map<String, Object>> undo(@PathVariable Long id) { return R.ok("已撤销最后一局", scoreService.undo(id, SecurityUtils.userId())); }

    @DeleteMapping("/{id}")
    public R<Void> remove(@PathVariable Long id) { scoreService.remove(id, SecurityUtils.userId()); return R.okMsg("已删除"); }
}
