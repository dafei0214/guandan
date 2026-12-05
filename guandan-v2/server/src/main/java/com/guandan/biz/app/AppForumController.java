package com.guandan.biz.app;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.ForumService;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** H5 掼蛋多专区论坛 & 专区管理员（版主）治理接口 */
@RestController
@RequestMapping("/api/app/forum")
@RequiredArgsConstructor
public class AppForumController {
    private final ForumService forum;

    private Long meOrNull() {
        LoginUser u = SecurityUtils.get();
        return u != null && LoginUser.TYPE_APP.equals(u.getUserType()) ? u.getUserId() : null;
    }

    @Data
    public static class PostBody {
        private Long zoneId;
        private String title;
        private String content;
        private String tags;
        private String imagesJson;
        private String refType;
        private Long refId;
    }

    @Data
    public static class ModBody {
        private String action;
        private String reason;
        private Integer days;
    }

    @Anonymous
    @GetMapping("/zones")
    public R<List<GdForumZone>> zones() { return R.ok(forum.listZones(meOrNull())); }

    @Anonymous
    @GetMapping("/zones/{id}")
    public R<Map<String, Object>> zoneDetail(@PathVariable Long id) { return R.ok(forum.zoneDetail(id, meOrNull())); }

    @PostMapping("/zones/{id}/join")
    public R<Map<String, Object>> toggleJoin(@PathVariable Long id) {
        boolean joined = forum.toggleJoinZone(id, SecurityUtils.userId());
        return R.ok(joined ? "已加入专区，现在可以发帖与回复" : "已退出该专区", Map.of("joined", joined));
    }

    @Anonymous
    @GetMapping("/posts")
    public R<PageResult<GdForumPost>> posts(@RequestParam(required = false) Long zoneId,
                                            @RequestParam(defaultValue = "recommend") String tab,
                                            @RequestParam(required = false) String keyword,
                                            @RequestParam(defaultValue = "1") long pageNum,
                                            @RequestParam(defaultValue = "12") long pageSize) {
        return R.ok(forum.listPosts(zoneId, tab, keyword, meOrNull(), pageNum, pageSize));
    }

    @Anonymous
    @GetMapping("/posts/{id}")
    public R<Map<String, Object>> postDetail(@PathVariable Long id) { return R.ok(forum.postDetail(id, meOrNull())); }

    @PostMapping("/posts")
    public R<GdForumPost> publish(@RequestBody PostBody b) {
        return R.ok("发帖成功", forum.publishPost(SecurityUtils.userId(), b.getZoneId(), b.getTitle(),
                b.getContent(), b.getTags(), b.getImagesJson(), b.getRefType(), b.getRefId()));
    }

    @PostMapping("/posts/{id}/reply")
    public R<GdForumComment> reply(@PathVariable Long id, @RequestBody Map<String, Object> b) {
        String content = b == null ? null : (String) b.get("content");
        Long parentId = b == null || b.get("parentId") == null ? null : Long.valueOf(String.valueOf(b.get("parentId")));
        return R.ok("回复成功", forum.reply(SecurityUtils.userId(), id, content, parentId));
    }

    @PostMapping("/posts/{id}/like")
    public R<Map<String, Object>> likePost(@PathVariable Long id) {
        boolean on = forum.toggleReact(SecurityUtils.userId(), 1, id, 1);
        return R.ok(on ? "已点赞" : "已取消点赞", Map.of("on", on));
    }

    @PostMapping("/posts/{id}/fav")
    public R<Map<String, Object>> favPost(@PathVariable Long id) {
        boolean on = forum.toggleReact(SecurityUtils.userId(), 1, id, 2);
        return R.ok(on ? "已收藏" : "已取消收藏", Map.of("on", on));
    }

    @PostMapping("/comments/{id}/like")
    public R<Map<String, Object>> likeComment(@PathVariable Long id) {
        boolean on = forum.toggleReact(SecurityUtils.userId(), 2, id, 1);
        return R.ok(Map.of("on", on));
    }

    /** ⭐ 版主 / 作者治理帖子（PIN/UNPIN/SINK/UNSINK/ESSENCE/UNESSENCE/LOCK/UNLOCK/DELETE_POST/DELETE_SELF） */
    @PostMapping("/posts/{id}/moderate")
    public R<GdForumPost> moderate(@PathVariable Long id, @RequestBody ModBody b) {
        GdForumPost p = forum.moderatePost(id, b == null ? "" : b.getAction(), b == null ? "" : b.getReason(), SecurityUtils.userId(), false);
        return R.ok("操作已生效", p);
    }

    @DeleteMapping("/comments/{id}")
    public R<Void> delComment(@PathVariable Long id, @RequestParam(required = false) String reason) {
        forum.deleteComment(id, reason, SecurityUtils.userId(), false);
        return R.okMsg("评论已删除");
    }

    /** 版主在专区禁言/解禁成员 */
    @PostMapping("/zones/{zoneId}/mute/{memberId}")
    public R<Void> mute(@PathVariable Long zoneId, @PathVariable Long memberId, @RequestBody(required = false) ModBody b) {
        int days = b == null || b.getDays() == null ? 1 : b.getDays();
        forum.muteMember(zoneId, memberId, days, b == null ? "" : b.getReason(), SecurityUtils.userId(), false);
        return R.okMsg(days > 0 ? "已禁言 " + days + " 天" : "已解除禁言");
    }

    @PostMapping("/report")
    public R<Void> report(@RequestBody Map<String, Object> b) {
        String tt = String.valueOf(b.getOrDefault("targetType", "post"));
        Long tid = Long.valueOf(String.valueOf(b.get("targetId")));
        String reason = String.valueOf(b.getOrDefault("reason", ""));
        forum.report(SecurityUtils.userId(), tt, tid, reason);
        return R.okMsg("举报已提交，版主与平台将尽快核查");
    }
}
