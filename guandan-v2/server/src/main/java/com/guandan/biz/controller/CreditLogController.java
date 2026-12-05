package com.guandan.biz.controller;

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

import java.util.*;

/** 约局信用记录与申诉处理 */
@RestController
@RequestMapping("/api/admin/gd/creditLog")
@RequiredArgsConstructor
public class CreditLogController extends BaseCrudController<GdCreditLogService, GdCreditLog> {
    @Override public String permPrefix() { return "gd:creditLog"; }
    @Override public String moduleName() { return "信用记录"; }
    private final NameHelper nameHelper;
    private final CreditService creditService;
    private final GdMatchService matchService;

    @Data
    public static class HandleBody { private Boolean pass; private String remark; }

    @Override
    protected void fill(List<GdCreditLog> list) {
        nameHelper.members(list, GdCreditLog::getMemberId, GdCreditLog::setMemberName);
        nameHelper.members(list, GdCreditLog::getReporterId, GdCreditLog::setReporterName);
        Set<Long> ids = new HashSet<>();
        list.forEach(x -> { if (x.getMatchId() != null) ids.add(x.getMatchId()); });
        Map<Long, String> t = new HashMap<>();
        if (!ids.isEmpty()) matchService.listByIds(ids).forEach(m -> t.put(m.getId(), m.getTitle()));
        list.forEach(x -> x.setMatchTitle(t.get(x.getMatchId())));
    }

    /** 后台新增 = 手动调整信用分 */
    @Override
    @PostMapping
    @Perm("@:add")
    @Log(title = "调整信用分", type = Log.BizType.UPDATE)
    public R<GdCreditLog> add(@RequestBody GdCreditLog body) {
        if (body.getMemberId() == null || body.getChangeScore() == null || body.getChangeScore() == 0) throw new BizException("请选择会员并填写非零调整分值");
        if (body.getReason() == null || body.getReason().isBlank()) throw new BizException("请填写调整原因");
        GdCreditLog l = creditService.change(body.getMemberId(), body.getMatchId(), CreditService.ADJUST, body.getChangeScore(), "后台调整：" + body.getReason(), null);
        return R.ok("已调整，当前信用分 " + l.getAfterScore(), l);
    }

    @Override
    protected void beforeSave(GdCreditLog e, boolean isAdd) { throw new BizException("信用记录不支持修改，如需更正请“调整信用分”或处理申诉"); }

    @PutMapping("/handle/{id}")
    @Perm("@:handle")
    @Log(title = "信用申诉处理", type = Log.BizType.AUDIT)
    public R<Void> handle(@PathVariable Long id, @RequestBody HandleBody b) {
        creditService.handle(id, Boolean.TRUE.equals(b.getPass()), b.getRemark(), SecurityUtils.get().getNickname());
        return R.okMsg(Boolean.TRUE.equals(b.getPass()) ? "申诉已通过，扣分已退回" : "已驳回申诉");
    }

    @GetMapping("/rules")
    @Perm("@:list")
    public R<Map<String, Object>> rules() { return R.ok(creditService.rules()); }
}
