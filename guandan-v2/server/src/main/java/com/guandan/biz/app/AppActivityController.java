package com.guandan.biz.app;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 活动中心：拼团开卡、限时领券 */
@RestController
@RequestMapping("/api/app/activity")
@RequiredArgsConstructor
public class AppActivityController {
    private final GroupBuyService groupBuyService;
    private final LikeService likeService;

    @Data
    public static class GroupBody { private Long baseId; }

    private static Long viewer() {
        LoginUser u = SecurityUtils.get();
        return u != null && LoginUser.TYPE_APP.equals(u.getUserType()) ? u.getUserId() : null;
    }

    @Anonymous
    @GetMapping("/list")
    public R<List<GdActivity>> list() { return R.ok(groupBuyService.list(viewer())); }

    @Anonymous
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        GdActivity a = groupBuyService.activity(id);
        groupBuyService.fill(new ArrayList<>(List.of(a)), viewer());
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("activity", a);
        if (a.getActivityType() == GroupBuyService.T_ACTIVITY_GROUP) r.put("teams", groupBuyService.openTeams(id));
        return R.ok(r);
    }

    @PostMapping("/{id}/claim")
    public R<GdMemberCoupon> claim(@PathVariable Long id) { return R.ok("领取成功，券已放入“我的优惠券”", groupBuyService.claim(id, SecurityUtils.userId())); }

    /** 发起拼团，返回团ID与待支付订单 */
    @PostMapping("/{id}/group")
    public R<Map<String, Object>> start(@PathVariable Long id, @RequestBody GroupBody b) {
        if (b.getBaseId() == null) throw new BizException("请选择会员卡适用基地");
        return R.ok(groupBuyService.start(id, SecurityUtils.userId(), b.getBaseId()));
    }

    @PostMapping("/team/{teamId}/join")
    public R<Map<String, Object>> join(@PathVariable Long teamId, @RequestBody GroupBody b) {
        if (b.getBaseId() == null) throw new BizException("请选择会员卡适用基地");
        return R.ok(groupBuyService.join(teamId, SecurityUtils.userId(), b.getBaseId()));
    }

    @Anonymous
    @GetMapping("/team/{teamId}")
    public R<Map<String, Object>> team(@PathVariable Long teamId) {
        GdGroupTeam t = groupBuyService.team(teamId);
        groupBuyService.fillTeams(new ArrayList<>(List.of(t)));
        GdActivity a = groupBuyService.activity(t.getActivityId());
        groupBuyService.fill(new ArrayList<>(List.of(a)), null);
        Long me = viewer();
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("team", t); r.put("activity", a);
        r.put("joined", me != null && t.getMembers().stream().anyMatch(x -> me.equals(x.get("memberId"))));
        return R.ok(r);
    }

    @GetMapping("/my/teams")
    public R<List<GdGroupTeam>> myTeams() { return R.ok(groupBuyService.myTeams(SecurityUtils.userId())); }

    /** 发起集赞 */
    @PostMapping("/{id}/like/start")
    public R<GdLikeTask> likeStart(@PathVariable Long id) { return R.ok(likeService.start(id, SecurityUtils.userId())); }

    @Anonymous
    @GetMapping("/like/{taskId}")
    public R<Map<String, Object>> likeDetail(@PathVariable Long taskId) { return R.ok(likeService.detail(taskId, viewer())); }

    @PostMapping("/like/{taskId}")
    public R<GdLikeTask> like(@PathVariable Long taskId) {
        GdLikeTask t = likeService.like(taskId, SecurityUtils.userId());
        return R.ok(t.getStatus() == LikeService.L_UNLOCKED ? "点赞成功，TA 已集满解锁啦" : "点赞成功，还差 " + (t.getTarget() - t.getLikedCount()) + " 个", t);
    }

    /** 输入助力码：先查到集赞，再点赞 */
    @Anonymous
    @GetMapping("/like/code/{code}")
    public R<Map<String, Object>> likeByCode(@PathVariable String code) { return R.ok(Map.of("taskId", likeService.byCode(code).getId())); }

    @PostMapping("/like/code/{code}")
    public R<GdLikeTask> likeCode(@PathVariable String code) { return like(likeService.byCode(code).getId()); }

    /** 演示环境：模拟牌友助力 */
    @PostMapping("/like/{taskId}/simulate")
    public R<GdLikeTask> simulate(@PathVariable Long taskId) {
        GdLikeTask t = likeService.simulate(taskId, SecurityUtils.userId());
        return R.ok(t.getStatus() == LikeService.L_UNLOCKED ? "模拟助力成功，已集满解锁" : "模拟助力成功，还差 " + (t.getTarget() - t.getLikedCount()) + " 个", t);
    }

    @GetMapping("/my/likes")
    public R<List<GdLikeTask>> myLikes() { return R.ok(likeService.my(SecurityUtils.userId())); }
}
