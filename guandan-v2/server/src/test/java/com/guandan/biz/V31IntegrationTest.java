package com.guandan.biz;

import com.guandan.biz.app.AppForumController;
import com.guandan.biz.app.AppImController;
import com.guandan.biz.app.AppMineController;
import com.guandan.biz.controller.ForumModLogController;
import com.guandan.biz.controller.ForumZoneController;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.core.PageResult;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * v3.1 掼蛋多专区论坛（版主置顶/沉底/加精/删帖/禁言/审计）+ 好友/陌生人私信/私聊/群组 IM 集成测试。
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "guandan.storage.type=local",
        "guandan.db.auto-init=false"
})
class V31IntegrationTest {

    @Autowired private AppForumController forumCtrl;
    @Autowired private AppImController imCtrl;
    @Autowired private AppMineController mineCtrl;
    @Autowired private ForumZoneController adminZoneCtrl;
    @Autowired private ForumModLogController adminModLogCtrl;
    @Autowired private GdMemberService memberService;
    @Autowired private GdForumPostService postService;

    @AfterEach
    void clear() { SecurityUtils.clear(); }

    private void loginApp(long uid, String name) {
        LoginUser u = new LoginUser();
        u.setUserId(uid); u.setUserType(LoginUser.TYPE_APP); u.setUsername("m" + uid); u.setNickname(name);
        SecurityUtils.set(u);
    }

    private void loginAdmin() {
        LoginUser u = new LoginUser();
        u.setUserId(1L); u.setUserType(LoginUser.TYPE_ADMIN); u.setUsername("admin"); u.setNickname("超管");
        SecurityUtils.set(u);
    }

    @Test
    void forumJoinPostReplyAndModerationLifecycle() {
        // 1. 公开查看 8 大专区
        assertTrue(forumCtrl.zones().getData().size() >= 8);

        // 2. 未加入专区 #2 的 member#12 发帖应被拦截
        loginApp(12L, "新牌友12");
        AppForumController.PostBody pb = new AppForumController.PostBody();
        pb.setZoneId(2L); pb.setTitle("测试茶馆发帖"); pb.setContent("这是一条文明交流测试帖子内容");
        assertThrows(BizException.class, () -> forumCtrl.publish(pb));

        // 3. 加入专区后成功发帖，敏感词被拦截
        assertEquals(Boolean.TRUE, forumCtrl.toggleJoin(2L).getData().get("joined"));
        AppForumController.PostBody bad = new AppForumController.PostBody();
        bad.setZoneId(2L); bad.setTitle("下注赢钱"); bad.setContent("测试赌博敏感词");
        assertThrows(BizException.class, () -> forumCtrl.publish(bad));

        GdForumPost created = forumCtrl.publish(pb).getData();
        assertNotNull(created.getId());

        // 4. 非版主尝试置顶应 403
        AppForumController.ModBody pin = new AppForumController.ModBody();
        pin.setAction("PIN");
        assertThrows(BizException.class, () -> forumCtrl.moderate(created.getId(), pin));

        // 5. 专区 #2 首席版主(member#1) 加精奖励 +20 掼豆（取消再加精不重复发！）
        int beansBefore = Optional.ofNullable(memberService.getById(12L).getBeans()).orElse(0);
        loginApp(1L, "首席版主");
        AppForumController.ModBody ess = new AppForumController.ModBody();
        ess.setAction("ESSENCE");
        forumCtrl.moderate(created.getId(), ess);
        int beansAfter = memberService.getById(12L).getBeans();
        assertEquals(beansBefore + 20, beansAfter);

        ess.setAction("UNESSENCE"); forumCtrl.moderate(created.getId(), ess);
        ess.setAction("ESSENCE"); forumCtrl.moderate(created.getId(), ess);
        assertEquals(beansAfter, memberService.getById(12L).getBeans()); // 防重！

        // 6. 置顶 -> 沉底（沉底后新回复不得刷新 last_reply_time！）
        forumCtrl.moderate(created.getId(), pin);
        assertEquals(1, postService.getById(created.getId()).getPinLevel());

        AppForumController.ModBody sink = new AppForumController.ModBody();
        sink.setAction("SINK");
        forumCtrl.moderate(created.getId(), sink);
        LocalDateTime sunkTime = postService.getById(created.getId()).getLastReplyTime();
        forumCtrl.reply(created.getId(), Map.of("content", "测试沉底帖回复不顶起"));
        assertEquals(sunkTime, postService.getById(created.getId()).getLastReplyTime());

        // 7. 专区列表排序：沉底帖排在最后
        PageResult<GdForumPost> page = forumCtrl.posts(2L, "recommend", null, 1L, 30L).getData();
        List<GdForumPost> rows = page.getRecords();
        assertEquals(created.getId(), rows.get(rows.size() - 1).getId());

        // 8. 版主禁言 member#12 -> 回复被拦截 403
        AppForumController.ModBody mute = new AppForumController.ModBody();
        mute.setDays(3); mute.setReason("测试禁言");
        forumCtrl.mute(2L, 12L, mute);
        loginApp(12L, "新牌友12");
        assertThrows(BizException.class, () -> forumCtrl.reply(created.getId(), Map.of("content", "禁言期间尝试发言")));

        // 9. 版主删帖 + 只读审计日志防删拦截
        loginApp(1L, "首席版主");
        AppForumController.ModBody delB = new AppForumController.ModBody();
        delB.setAction("DELETE_POST"); delB.setReason("测试删帖");
        forumCtrl.moderate(created.getId(), delB);
        assertEquals(2, postService.getById(created.getId()).getStatus());

        loginAdmin();
        assertThrows(BizException.class, () -> adminModLogCtrl.remove(List.of(1L)));
    }

    @Test
    void imStrangerLimitFriendsRecallAndGroupGovernance() {
        // 1. 陌生人私信防骚扰：member#15 向非好友 member#16 未回复前最多发 3 条纯文字
        loginApp(15L, "牌友15");
        GdImConv dm = imCtrl.openDirect(16L).getData();
        assertEquals(3, dm.getConvType());
        AppImController.SendBody sb = new AppImController.SendBody();
        sb.setMsgType(1);
        for (int i = 1; i <= 3; i++) {
            sb.setContent("你好打招呼 #" + i);
            sb.setClientMsgId("idem-" + i);
            assertNotNull(imCtrl.send(dm.getId(), sb).getData().getId());
        }
        // 第 4 条被拦截
        sb.setContent("第4条骚扰"); sb.setClientMsgId("idem-4");
        assertThrows(BizException.class, () -> imCtrl.send(dm.getId(), sb));

        // 幂等重发 idem-1 返回原消息不报错
        sb.setContent("你好打招呼 #1"); sb.setClientMsgId("idem-1");
        assertEquals(1L, imCtrl.send(dm.getId(), sb).getData().getMsgSeq());

        // 2. 好友申请 -> 同意 -> 自动升级为好友单聊(convType=1)
        GdFriendApply ap = imCtrl.apply(Map.of("toMemberId", 16L, "helloMsg", "约个周末场")).getData();
        loginApp(16L, "牌友16");
        imCtrl.handle(ap.getId(), true);
        GdImConv upgraded = imCtrl.openDirect(15L).getData();
        assertEquals(1, upgraded.getConvType());

        // 3. 2 分钟内撤回消息 & 敏感词拦截
        AppImController.SendBody m1 = new AppImController.SendBody();
        m1.setMsgType(1); m1.setContent("发错了马上撤回");
        GdImMsg sent = imCtrl.send(upgraded.getId(), m1).getData();
        imCtrl.recall(sent.getId());

        AppImController.SendBody badMsg = new AppImController.SendBody();
        badMsg.setMsgType(1); badMsg.setContent("今晚下注赌博赢钱");
        assertThrows(BizException.class, () -> imCtrl.send(upgraded.getId(), badMsg));

        // 4. 创建群组 + 邀请码入群 + 全员禁言拦截 + 退出
        loginApp(15L, "群主15");
        AppImController.GroupBody gb = new AppImController.GroupBody();
        gb.setName("沙坪坝测试牌友群"); gb.setNotice("文明交流");
        GdImGroup grp = imCtrl.createGroup(gb).getData();
        assertNotNull(grp.getInviteCode());

        loginApp(17L, "成员17");
        imCtrl.joinGroup(Map.of("inviteCode", grp.getInviteCode()));

        loginApp(15L, "群主15");
        AppImController.GroupBody upd = new AppImController.GroupBody();
        upd.setMuteAll(1);
        imCtrl.updateGroup(grp.getId(), upd);

        loginApp(17L, "成员17");
        AppImController.SendBody gm = new AppImController.SendBody();
        gm.setMsgType(1); gm.setContent("全员禁言尝试发言");
        assertThrows(BizException.class, () -> imCtrl.send(grp.getConvId(), gm));

        // 5. 未读角标聚合
        loginApp(1L, "主测会员");
        Map<String, Object> info = mineCtrl.info().getData();
        assertNotNull(info.get("imUnread"));
        assertNotNull(info.get("friendApplies"));
    }
}
