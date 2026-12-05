package com.guandan.biz.controller;

import com.guandan.biz.entity.GdMember;
import com.guandan.biz.entity.GdMemberRealAuth;
import com.guandan.biz.service.GdMemberRealAuthService;
import com.guandan.biz.service.GdMemberService;
import com.guandan.biz.service.RealAuthComplianceService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/** PC 后台：会员实名认证与未成年人核验审核台（只读防篡改 + 专用审核接口） */
@RestController
@RequestMapping("/api/admin/gd/realAuth")
@RequiredArgsConstructor
public class RealAuthController extends BaseCrudController<GdMemberRealAuthService, GdMemberRealAuth> {
    private final RealAuthComplianceService complianceService;
    private final GdMemberService memberService;

    @Override public String permPrefix() { return "gd:realAuth"; }
    @Override public String moduleName() { return "实名认证台账"; }
    @Override protected boolean readOnly() { return true; }

    @Data
    public static class AuditBody {
        private boolean approve;
        private String remark;
    }

    @Override
    protected void fill(List<GdMemberRealAuth> list) {
        if (list == null || list.isEmpty()) return;
        Set<Long> mids = list.stream().map(GdMemberRealAuth::getMemberId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, GdMember> mm = mids.isEmpty() ? Map.of() : memberService.listByIds(mids).stream()
                .collect(Collectors.toMap(GdMember::getId, x -> x, (a, b) -> a));
        for (GdMemberRealAuth r : list) {
            GdMember m = mm.get(r.getMemberId());
            if (m != null) {
                r.setMemberName(m.getNickname());
                String p = m.getPhone();
                r.setMemberPhone(p != null && p.length() == 11 ? p.substring(0, 3) + "****" + p.substring(7) : p);
            }
        }
    }

    @PostMapping("/{id}/audit")
    @Perm("@:audit")
    @Log(title = "审核会员实名认证", type = Log.BizType.UPDATE)
    public R<GdMemberRealAuth> audit(@PathVariable Long id, @RequestBody AuditBody body) {
        GdMemberRealAuth rec = complianceService.auditRealAuth(id, body.isApprove(), body.getRemark(), SecurityUtils.username());
        return R.ok(body.isApprove() ? "已审核通过" : "已驳回申请", rec);
    }
}
