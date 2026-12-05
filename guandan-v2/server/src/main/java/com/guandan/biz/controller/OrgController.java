package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.GdBase;
import com.guandan.biz.entity.GdOrg;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 俱乐部与连锁门店组织管理 */
@RestController
@RequestMapping("/api/admin/gd/org")
@RequiredArgsConstructor
public class OrgController extends BaseCrudController<GdOrgService, GdOrg> {
    @Override public String permPrefix() { return "gd:org"; }
    @Override public String moduleName() { return "俱乐部与门店"; }
    private final NameHelper nameHelper;
    private final GdBaseService baseService;
    private final V25BizService v25;

    @Override
    protected void fill(List<GdOrg> list) {
        nameHelper.members(list, GdOrg::getOwnerMemberId, GdOrg::setOwnerName);
        for (GdOrg o : list) {
            o.setBaseCount((int) baseService.count(new LambdaQueryWrapper<GdBase>().eq(GdBase::getOrgId, o.getId())));
        }
    }

    @Override
    protected void beforeSave(GdOrg o, boolean isAdd) {
        if (isAdd) {
            if (o.getAuditStatus() == null) o.setAuditStatus(1);
            if (o.getMemberCount() == null) o.setMemberCount(1);
            if (o.getStatus() == null) o.setStatus(0);
        }
    }

    @PostMapping("/{id}/audit")
    @Perm("gd:org:audit")
    @Log(title = "组织入驻审核", type = Log.BizType.UPDATE)
    public R<Void> audit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        int st = Integer.parseInt(String.valueOf(body.getOrDefault("auditStatus", 1)));
        String remark = body.get("auditRemark") == null ? "" : String.valueOf(body.get("auditRemark"));
        v25.auditOrg(id, st, remark);
        return R.okMsg(st == 1 ? "审核已通过" : "已驳回申请");
    }
}
