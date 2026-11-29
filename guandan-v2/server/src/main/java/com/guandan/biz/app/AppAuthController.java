package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.GdMember;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.RedisCache;
import com.guandan.framework.auth.*;
import com.guandan.system.controller.AuthController;
import com.guandan.system.service.AsyncLogService;
import com.guandan.system.service.ConfigService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** H5/小程序会员登录注册 */
@RestController
@RequestMapping("/api/app/auth")
@RequiredArgsConstructor
public class AppAuthController {
    private final CaptchaService captchaService;
    private final TokenService tokenService;
    private final GdMemberService memberService;
    private final MemberBizService memberBizService;
    private final CouponBizService couponBizService;
    private final ComplianceService complianceService;
    private final AsyncLogService asyncLogService;
    private final ConfigService configService;
    private final RedisCache redisCache;

    @Data
    public static class LoginBody {
        private String phone;
        private String password;
        private String code;
        private String uuid;
        private boolean rememberMe;
        private String nickname;
        private String inviteCode;
    }

    @Anonymous
    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody LoginBody b) {
        String phone = Optional.ofNullable(b.getPhone()).orElse("").trim();
        try {
            captchaService.verify(b.getUuid(), b.getCode());
            String lockKey = "login:fail:app:" + phone;
            long maxRetry = configService.getLong("sys.login.maxRetry", 5);
            String fails = redisCache.getStr(lockKey);
            if (fails != null && Long.parseLong(fails) >= maxRetry) throw new BizException("密码错误次数过多，请稍后再试");
            GdMember m = memberService.getOne(new LambdaQueryWrapper<GdMember>().eq(GdMember::getPhone, phone));
            if (m == null || m.getPassword() == null || !AuthController.ENCODER.matches(b.getPassword(), m.getPassword())) {
                redisCache.increment(lockKey, configService.getLong("sys.login.lockMinutes", 10), TimeUnit.MINUTES);
                throw new BizException("手机号或密码错误");
            }
            if (m.getStatus() == 1) throw new BizException("账号已停用，请联系客服");
            redisCache.delete(lockKey);
            return R.ok(issue(m, b.isRememberMe(), "登录成功"));
        } catch (BizException e) {
            asyncLogService.loginLog(phone.isEmpty() ? "未知" : phone, LoginUser.TYPE_APP, false, e.getMessage());
            throw e;
        }
    }

    @Anonymous
    @PostMapping("/register")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> register(@RequestBody LoginBody b) {
        captchaService.verify(b.getUuid(), b.getCode());
        String phone = Optional.ofNullable(b.getPhone()).orElse("").trim();
        if (!phone.matches("^1\\d{10}$")) throw new BizException("请输入正确的手机号");
        AuthController.checkPassword(b.getPassword());
        if (memberService.count(new LambdaQueryWrapper<GdMember>().eq(GdMember::getPhone, phone)) > 0) throw new BizException("该手机号已注册，请直接登录");
        complianceService.check(b.getNickname());
        GdMember inviter = null;
        if (b.getInviteCode() != null && !b.getInviteCode().isBlank()) {
            inviter = memberService.getOne(new LambdaQueryWrapper<GdMember>().eq(GdMember::getInviteCode, b.getInviteCode().trim().toUpperCase()));
            if (inviter == null) throw new BizException("邀请码无效");
        }
        GdMember m = new GdMember();
        m.setPhone(phone);
        m.setPassword(AuthController.ENCODER.encode(b.getPassword()));
        m.setNickname(b.getNickname() == null || b.getNickname().isBlank() ? "掼友" + phone.substring(7) : b.getNickname().trim());
        m.setInviteCode(memberBizService.newInviteCode());
        m.setInviterId(inviter == null ? null : inviter.getId());
        m.setRankLevel(1);
        m.setPoints(0);
        m.setMatchCount(0);
        m.setStatus(0);
        m.setGender(0);
        memberService.save(m);
        couponBizService.issueByScene(CouponBizService.SCENE_REGISTER, m.getId(), CouponBizService.SOURCE_REGISTER);
        if (inviter != null) couponBizService.inviteReward(inviter.getId(), m.getId());
        return R.ok(issue(m, b.isRememberMe(), "注册并登录"));
    }

    private Map<String, Object> issue(GdMember m, boolean remember, String msg) {
        LoginUser lu = new LoginUser();
        lu.setUserType(LoginUser.TYPE_APP);
        lu.setUserId(m.getId());
        lu.setUsername(m.getPhone());
        lu.setNickname(m.getNickname());
        String token = tokenService.create(lu, remember);
        GdMember u = new GdMember();
        u.setId(m.getId());
        u.setLastLoginTime(LocalDateTime.now());
        memberService.updateById(u);
        asyncLogService.loginLog(m.getPhone(), LoginUser.TYPE_APP, true, msg + (remember ? "（记住30天）" : ""));
        Map<String, Object> r = new HashMap<>();
        r.put("token", token);
        r.put("expireTime", lu.getExpireTime());
        return r;
    }

    @PostMapping("/logout")
    public R<Void> logout() {
        LoginUser u = SecurityUtils.required();
        tokenService.remove(u.getToken());
        asyncLogService.loginLog(u.getUsername(), u.getUserType(), true, "退出登录");
        return R.ok();
    }

    @PutMapping("/password")
    public R<Void> password(@RequestBody AuthController.PwdBody b) {
        LoginUser lu = SecurityUtils.required();
        GdMember m = memberService.getById(lu.getUserId());
        if (!AuthController.ENCODER.matches(b.getOldPassword(), m.getPassword())) throw new BizException("原密码错误");
        AuthController.checkPassword(b.getNewPassword());
        GdMember u = new GdMember();
        u.setId(m.getId());
        u.setPassword(AuthController.ENCODER.encode(b.getNewPassword()));
        memberService.updateById(u);
        tokenService.remove(lu.getToken());
        return R.okMsg("密码修改成功，请重新登录");
    }
}
