package com.guandan.biz.app;

import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 牌友：个人主页、关注/好友、常约牌友、段位门槛 */
@RestController
@RequestMapping("/api/app/social")
@RequiredArgsConstructor
public class AppSocialController {
    private final SocialService socialService;
    private final MemberBizService memberBizService;

    private static Long viewer() {
        LoginUser u = SecurityUtils.get();
        return u != null && LoginUser.TYPE_APP.equals(u.getUserType()) ? u.getUserId() : null;
    }

    /** 个人主页：段位信用、战绩、互评汇总、关注数、与我的关系 */
    @Anonymous
    @GetMapping("/member/{id}")
    public R<Map<String, Object>> profile(@PathVariable Long id) { return R.ok(socialService.profile(id, viewer())); }

    @PostMapping("/follow/{id}")
    public R<Map<String, Object>> follow(@PathVariable Long id, @RequestParam(defaultValue = "true") boolean on) {
        boolean mutual = socialService.follow(SecurityUtils.userId(), id, on);
        return R.ok(on ? (mutual ? "已互相关注，你们现在是牌友了" : "已关注") : "已取消关注", Map.of("following", on, "mutual", mutual));
    }

    /** type = friends 互关牌友 / partners 常约牌友 / following 我关注的 / followers 关注我的 */
    @GetMapping("/friends")
    public R<List<Map<String, Object>>> friends(@RequestParam(defaultValue = "friends") String type) {
        return R.ok(socialService.friends(SecurityUtils.userId(), type));
    }

    @Anonymous
    @GetMapping("/rules")
    public R<Map<String, Object>> rules() {
        Map<String, Object> r = new LinkedHashMap<>(socialService.rules());
        r.put("rankSteps", memberBizService.rankSteps());
        return R.ok(r);
    }
}
