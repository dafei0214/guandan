package com.guandan.biz.controller;

import com.guandan.biz.entity.GdForumZone;
import com.guandan.biz.entity.GdForumZoneMember;
import com.guandan.biz.service.ForumService;
import com.guandan.biz.service.GdForumZoneService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** PC 后台：论坛专区与版主委任 */
@RestController
@RequestMapping("/api/admin/gd/forumZone")
@RequiredArgsConstructor
public class ForumZoneController extends BaseCrudController<GdForumZoneService, GdForumZone> {
    @Override public String permPrefix() { return "gd:forumZone"; }
    @Override public String moduleName() { return "论坛专区"; }
    private final ForumService forumService;

    @Override
    protected void beforeSave(GdForumZone z, boolean isAdd) {
        if (z.getName() == null || z.getName().isBlank()) throw new BizException("专区名称不能为空");
        if (z.getSlug() == null || z.getSlug().isBlank()) throw new BizException("专区标识不能为空");
        if (z.getJoinMode() == null) z.setJoinMode(0);
        if (z.getNeedJoinPost() == null) z.setNeedJoinPost(1);
        if (z.getPostMode() == null) z.setPostMode(0);
        if (z.getSort() == null) z.setSort(10);
        if (z.getStatus() == null) z.setStatus(0);
        if (isAdd) { if (z.getMemberCount() == null) z.setMemberCount(0); if (z.getPostCount() == null) z.setPostCount(0); }
    }

    @GetMapping("/{zoneId}/members")
    @Perm("gd:forumZone:list")
    public R<List<GdForumZoneMember>> members(@PathVariable Long zoneId) {
        return R.ok(forumService.listZoneMembers(zoneId));
    }

    @PostMapping("/{zoneId}/moderator")
    @Perm("gd:forumZone:edit")
    @Log(title = "论坛专区·委任版主", type = Log.BizType.UPDATE)
    public R<Void> setMod(@PathVariable Long zoneId, @RequestBody Map<String, Object> body) {
        Long memberId = Long.valueOf(String.valueOf(body.get("memberId")));
        int role = Integer.parseInt(String.valueOf(body.getOrDefault("role", 1)));
        forumService.setModerator(zoneId, memberId, role, SecurityUtils.userId());
        return R.okMsg("专区角色已更新");
    }

    @PostMapping("/{zoneId}/mute")
    @Perm("gd:forumZone:edit")
    @Log(title = "论坛专区·禁言解禁", type = Log.BizType.UPDATE)
    public R<Void> mute(@PathVariable Long zoneId, @RequestBody Map<String, Object> body) {
        Long memberId = Long.valueOf(String.valueOf(body.get("memberId")));
        int days = Integer.parseInt(String.valueOf(body.getOrDefault("days", 0)));
        String reason = String.valueOf(body.getOrDefault("reason", ""));
        forumService.muteMember(zoneId, memberId, days, reason, SecurityUtils.userId(), true);
        return R.okMsg(days > 0 ? "已禁言 " + days + " 天" : "已解除禁言");
    }
}
