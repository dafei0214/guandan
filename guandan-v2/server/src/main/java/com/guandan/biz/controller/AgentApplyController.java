package com.guandan.biz.controller;

import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.GdAgentMapper;
import com.guandan.biz.mapper.GdMemberMapper;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/** 代理入驻申请审核 */
@RestController
@RequestMapping("/api/admin/gd/agentApply")
@RequiredArgsConstructor
public class AgentApplyController extends BaseCrudController<GdAgentApplyService, GdAgentApply> {
    @Override public String permPrefix() { return "gd:agentApply"; }
    @Override public String moduleName() { return "代理申请"; }

    private final NameHelper nameHelper;
    private final GdAgentMapper agentMapper;
    private final GdMemberMapper memberMapper;
    private final PromoBizService promoBizService;

    @Override
    protected void fill(List<GdAgentApply> list) {
        if (list.isEmpty()) return;
        nameHelper.members(list, GdAgentApply::getMemberId, GdAgentApply::setMemberName);
        Set<Long> pids = list.stream().map(GdAgentApply::getParentAgentId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (!pids.isEmpty()) {
            Map<Long, GdAgent> pm = agentMapper.selectBatchIds(pids).stream().collect(Collectors.toMap(GdAgent::getId, x -> x));
            Set<Long> mids = pm.values().stream().map(GdAgent::getMemberId).collect(Collectors.toSet());
            Map<Long, GdMember> mm = mids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
            for (GdAgentApply a : list) {
                GdAgent p = pm.get(a.getParentAgentId());
                if (p != null) {
                    GdMember gm = mm.get(p.getMemberId());
                    a.setParentName(p.getCity() + "·" + (gm == null ? "#" + p.getMemberId() : gm.getNickname()));
                }
            }
        }
    }

    @PostMapping("/{id}/audit")
    @Perm("gd:agentApply:audit")
    @Log(title = "代理申请审核", type = Log.BizType.UPDATE)
    public R<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean approve = !Boolean.FALSE.equals(body.get("approve"));
        String remark = body.get("remark") == null ? "" : String.valueOf(body.get("remark"));
        promoBizService.adminAuditApply(id, approve, remark, SecurityUtils.username());
        return R.okMsg(approve ? "审核通过，已开通代理身份" : "已驳回申请");
    }
}
