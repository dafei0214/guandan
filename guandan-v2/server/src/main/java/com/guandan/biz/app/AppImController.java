package com.guandan.biz.app;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.ImService;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** H5 好友 / 陌生人私信 / 1v1 私聊 / 多人群组 IM 接口 */
@RestController
@RequestMapping("/api/app/im")
@RequiredArgsConstructor
public class AppImController {
    private final ImService im;

    @Data
    public static class SendBody {
        private Integer msgType;
        private String content;
        private String extraJson;
        private String clientMsgId;
        private Long replyMsgId;
    }

    @Data
    public static class GroupBody {
        private String name;
        private Integer groupType;
        private Long refId;
        private String notice;
        private Integer muteAll;
        private Integer joinMode;
        private List<Long> memberIds;
    }

    // ---- 好友与拉黑 ----
    @GetMapping("/users/search")
    public R<List<Map<String, Object>>> search(@RequestParam String keyword) {
        return R.ok(im.searchUsers(SecurityUtils.userId(), keyword));
    }

    @GetMapping("/friends")
    public R<List<GdFriend>> friends(@RequestParam(defaultValue = "false") boolean includeBlocked) {
        return R.ok(im.listFriends(SecurityUtils.userId(), includeBlocked));
    }

    @GetMapping("/friends/applies")
    public R<List<GdFriendApply>> applies() {
        return R.ok(im.listApplies(SecurityUtils.userId()));
    }

    @PostMapping("/friends/apply")
    public R<GdFriendApply> apply(@RequestBody Map<String, Object> b) {
        Long toId = Long.valueOf(String.valueOf(b.get("toMemberId")));
        String hello = b.get("helloMsg") == null ? "" : String.valueOf(b.get("helloMsg"));
        String src = b.get("source") == null ? "search" : String.valueOf(b.get("source"));
        return R.ok("好友申请已发送", im.sendFriendApply(SecurityUtils.userId(), toId, hello, src));
    }

    @PostMapping("/friends/applies/{id}/handle")
    public R<Void> handle(@PathVariable Long id, @RequestParam boolean accept) {
        im.handleFriendApply(SecurityUtils.userId(), id, accept);
        return R.okMsg(accept ? "已同意，成为好友" : "已拒绝申请");
    }

    @PutMapping("/friends/{friendId}")
    public R<Void> updateFriend(@PathVariable Long friendId, @RequestBody Map<String, Object> b) {
        String alias = b.containsKey("alias") ? String.valueOf(b.get("alias")) : null;
        Integer star = b.get("isStar") == null ? null : Integer.valueOf(String.valueOf(b.get("isStar")));
        im.updateFriend(SecurityUtils.userId(), friendId, alias, star);
        return R.okMsg("已更新好友备注");
    }

    @PostMapping("/friends/{targetId}/block")
    public R<Void> block(@PathVariable Long targetId, @RequestParam(defaultValue = "true") boolean block) {
        im.toggleBlock(SecurityUtils.userId(), targetId, block);
        return R.okMsg(block ? "已拉黑对方" : "已取消拉黑");
    }

    @DeleteMapping("/friends/{friendId}")
    public R<Void> removeFriend(@PathVariable Long friendId) {
        im.removeFriend(SecurityUtils.userId(), friendId);
        return R.okMsg("已删除好友");
    }

    // ---- 会话 / 私信 / 私聊 ----
    @PostMapping("/convs/direct/{targetId}")
    public R<GdImConv> openDirect(@PathVariable Long targetId) {
        return R.ok(im.openDirectConv(SecurityUtils.userId(), targetId));
    }

    @GetMapping("/convs")
    public R<Map<String, Object>> convs() {
        return R.ok(im.listConvs(SecurityUtils.userId()));
    }

    @GetMapping("/convs/{id}/messages")
    public R<Map<String, Object>> messages(@PathVariable Long id,
                                           @RequestParam(required = false) Long afterSeq,
                                           @RequestParam(defaultValue = "true") boolean markRead) {
        return R.ok(im.roomMessages(SecurityUtils.userId(), id, afterSeq, markRead));
    }

    @PostMapping("/convs/{id}/messages")
    public R<GdImMsg> send(@PathVariable Long id, @RequestBody SendBody b) {
        return R.ok(im.sendMsg(SecurityUtils.userId(), id, b.getMsgType(), b.getContent(), b.getExtraJson(), b.getClientMsgId(), b.getReplyMsgId()));
    }

    @PostMapping("/messages/{msgId}/recall")
    public R<Void> recall(@PathVariable Long msgId) {
        im.recallMsg(SecurityUtils.userId(), msgId);
        return R.okMsg("已撤回消息");
    }

    @PutMapping("/convs/{id}/pref")
    public R<Void> pref(@PathVariable Long id, @RequestBody Map<String, Integer> b) {
        im.setConvPref(SecurityUtils.userId(), id, b.get("isPinned"), b.get("isMuted"));
        return R.ok();
    }

    // ---- 多人群组 ----
    @GetMapping("/groups")
    public R<List<GdImGroup>> groups(@RequestParam(defaultValue = "false") boolean onlyMine) {
        return R.ok(im.listGroups(SecurityUtils.userId(), onlyMine));
    }

    @PostMapping("/groups")
    public R<GdImGroup> createGroup(@RequestBody GroupBody b) {
        return R.ok("群组创建成功", im.createGroup(SecurityUtils.userId(), b.getName(), b.getGroupType(), b.getRefId(), b.getNotice(), b.getMemberIds()));
    }

    @PostMapping("/groups/join")
    public R<GdImGroup> joinGroup(@RequestBody Map<String, Object> b) {
        Long gid = b.get("groupId") == null ? null : Long.valueOf(String.valueOf(b.get("groupId")));
        String code = b.get("inviteCode") == null ? null : String.valueOf(b.get("inviteCode"));
        return R.ok("已加入群聊", im.joinGroup(SecurityUtils.userId(), gid, code));
    }

    @GetMapping("/groups/{id}")
    public R<Map<String, Object>> groupDetail(@PathVariable Long id) {
        return R.ok(im.groupDetail(SecurityUtils.userId(), id));
    }

    @PutMapping("/groups/{id}")
    public R<Void> updateGroup(@PathVariable Long id, @RequestBody GroupBody b) {
        im.updateGroup(SecurityUtils.userId(), id, b.getName(), b.getNotice(), b.getMuteAll(), b.getJoinMode());
        return R.okMsg("群设置已保存");
    }

    @PostMapping("/groups/{id}/members/{targetId}")
    public R<Void> memberAction(@PathVariable Long id, @PathVariable Long targetId, @RequestBody Map<String, Object> b) {
        String act = String.valueOf(b.getOrDefault("action", ""));
        Integer hrs = b.get("muteHours") == null ? null : Integer.valueOf(String.valueOf(b.get("muteHours")));
        im.groupMemberAction(SecurityUtils.userId(), id, targetId, act, hrs);
        return R.okMsg("操作成功");
    }

    @PostMapping("/groups/{id}/quit")
    public R<Void> quit(@PathVariable Long id) {
        im.quitOrDismissGroup(SecurityUtils.userId(), id);
        return R.okMsg("已退出/解散群组");
    }
}
