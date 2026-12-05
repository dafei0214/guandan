package com.guandan.biz.controller;

import com.guandan.biz.entity.GdForumPost;
import com.guandan.biz.service.ForumService;
import com.guandan.biz.service.GdForumPostService;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** PC 后台：帖子治理（全站置顶/专区置顶/沉底/加精/锁评/屏蔽/恢复） */
@RestController
@RequestMapping("/api/admin/gd/forumPost")
@RequiredArgsConstructor
public class ForumPostController extends BaseCrudController<GdForumPostService, GdForumPost> {
    @Override public String permPrefix() { return "gd:forumPost"; }
    @Override public String moduleName() { return "帖子治理"; }
    private final ForumService forumService;

    @Override
    protected void fill(List<GdForumPost> list) {
        forumService.fillPosts(list, null);
    }

    @PostMapping("/{id}/moderate")
    @Perm("gd:forumPost:edit")
    @Log(title = "帖子治理·版务操作", type = Log.BizType.UPDATE)
    public R<GdForumPost> moderate(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String action = body == null ? "" : body.get("action");
        String reason = body == null ? "" : body.get("reason");
        return R.ok("治理操作已执行", forumService.moderatePost(id, action, reason, SecurityUtils.userId(), true));
    }
}
