package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.GdMember;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.RedisCache;
import com.guandan.common.utils.ServletUtils;
import com.guandan.framework.auth.*;
import com.guandan.system.controller.AuthController;
import com.guandan.system.service.AsyncLogService;
import com.guandan.system.service.ConfigService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** H5/小程序会员登录注册（支持密码、免实名短信验证码、模拟微信手机号一键授权） */
@RestController
@RequestMapping("/api/app/auth")
@RequiredArgsConstructor
public class AppAuthController {
    private static final SecureRandom RND = new SecureRandom();
    private static final String SMS_CODE_KEY = "sms:code:";
    private static final String SMS_CD_KEY = "sms:cd:";
    private static final String SMS_FAIL_KEY = "sms:fail:";
    private static final String SMS_IP_KEY = "sms:ip:";
    private static final long SMS_MAX_RETRY = 5L;

    private final CaptchaService captchaService;
    private final TokenService tokenService;
    private final GdMemberService memberService;
    private final MemberBizService memberBizService;
    private final CouponBizService couponBizService;
    private final ComplianceService complianceService;
    private final AsyncLogService asyncLogService;
    private final ConfigService configService;
    private final RedisCache redisCache;
    private final PromoBizService promoBizService;

    @Data
    public static class LoginBody {
        private String phone;
        private String password;
        private String code;
        private String uuid;
        private String smsCode;
        private String wxOpenid;
        private String wxCode;
        private boolean rememberMe;
        private String nickname;
        private String inviteCode;
        private String channelCode;
    }

    @Data
    public static class PwdChangeBody {
        private String oldPassword;
        private String newPassword;
        private String smsCode;
    }

    private static String clientIp(HttpServletRequest req) {
        if (req == null) return null;
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        return req.getRemoteAddr();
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

    /** 手机号密码注册（免实名：不要求真实姓名，默认隐藏手机号隐私） */
    @Anonymous
    @PostMapping("/register")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> register(@RequestBody LoginBody b, HttpServletRequest req) {
        captchaService.verify(b.getUuid(), b.getCode());
        String phone = Optional.ofNullable(b.getPhone()).orElse("").trim();
        if (!phone.matches("^1\\d{10}$")) throw new BizException("请输入正确的手机号");
        AuthController.checkPassword(b.getPassword());
        if (memberService.count(new LambdaQueryWrapper<GdMember>().eq(GdMember::getPhone, phone)) > 0)
            throw new BizException("该手机号已注册，请直接登录");
        complianceService.check(b.getNickname());
        if (b.getInviteCode() != null && !b.getInviteCode().isBlank() && promoBizService.resolvePromoter(b.getInviteCode(), b.getChannelCode()) == null) {
            throw new BizException("邀请码/推广码无效");
        }
        GdMember m = createMember(phone, AuthController.ENCODER.encode(b.getPassword()), b.getNickname(), 1, null,
                b.getInviteCode(), b.getChannelCode(), "code", clientIp(req));
        return R.ok(issue(m, b.isRememberMe(), "密码注册并登录"));
    }

    /** 发送 6 位短信验证码（代码默认关闭 mock，仅 gd.sms.mock=true 演示模式返回 demoCode） */
    @Anonymous
    @PostMapping("/sms/send")
    public R<Map<String, Object>> sendSms(@RequestBody LoginBody b) {
        String phone = Optional.ofNullable(b.getPhone()).orElse("").trim();
        if (!phone.matches("^1\\d{10}$")) throw new BizException("请输入正确的手机号");
        if (redisCache.getStr(SMS_CD_KEY + phone) != null) throw new BizException("发送过于频繁，请 60 秒后再试");
        HttpServletRequest req = ServletUtils.request();
        if (req != null) {
            String ip = ServletUtils.ip(req);
            if (ip != null && !ip.isBlank()) {
                long ipLimit = configService.getLong("gd.sms.ipHourLimit", 20L);
                String ipKey = SMS_IP_KEY + ip;
                String used = redisCache.getStr(ipKey);
                if (used != null && Long.parseLong(used) >= ipLimit) {
                    throw new BizException("当前网络发送验证码过于频繁，请 1 小时后再试");
                }
                redisCache.increment(ipKey, 1, TimeUnit.HOURS);
            }
        }
        String code = String.format("%06d", RND.nextInt(1_000_000));
        redisCache.set(SMS_CODE_KEY + phone, code, 5, TimeUnit.MINUTES);
        redisCache.set(SMS_CD_KEY + phone, "1", 60, TimeUnit.SECONDS);
        redisCache.delete(SMS_FAIL_KEY + phone);
        boolean mock = configService.getBool("gd.sms.mock", false);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("mock", mock);
        res.put("expireSeconds", 300);
        if (mock) res.put("demoCode", code);
        return R.ok(mock ? "演示验证码已生成：" + code : "验证码已发送，5 分钟内有效", res);
    }

    /** 短信验证码登录/免密免实名一键注册 */
    @Anonymous
    @PostMapping("/sms/login")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> smsLogin(@RequestBody LoginBody b, HttpServletRequest req) {
        String phone = Optional.ofNullable(b.getPhone()).orElse("").trim();
        String sms = Optional.ofNullable(b.getSmsCode()).orElse("").trim();
        if (!phone.matches("^1\\d{10}$")) throw new BizException("请输入正确的手机号");
        verifySmsCode(phone, sms);
        GdMember m = memberService.getOne(new LambdaQueryWrapper<GdMember>().eq(GdMember::getPhone, phone));
        boolean isNew = false;
        if (m == null) {
            isNew = true;
            complianceService.check(b.getNickname());
            String randPwd = "Gd" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            m = createMember(phone, AuthController.ENCODER.encode(randPwd), b.getNickname(), 2, null,
                    b.getInviteCode(), b.getChannelCode(), "link", clientIp(req));
        } else if (m.getStatus() == 1) {
            throw new BizException("账号已停用，请联系客服");
        }
        Map<String, Object> data = issue(m, b.isRememberMe(), isNew ? "短信验证码注册并登录" : "短信验证码登录");
        data.put("isNew", isNew);
        return R.ok(isNew ? "注册成功" : "登录成功", data);
    }

    /** 微信手机号一键授权登录（H5 演示环境走模拟授权，已预留小程序 wx.login / openid 合并） */
    @Anonymous
    @PostMapping("/wx-phone")
    @Transactional(rollbackFor = Exception.class)
    public R<Map<String, Object>> wxPhoneLogin(@RequestBody LoginBody b, HttpServletRequest req) {
        boolean mock = configService.getBool("gd.wx.login.mock", false);
        if (!mock) {
            throw new BizException("当前为正式模式，请在微信小程序内完成手机号授权");
        }
        String phone = Optional.ofNullable(b.getPhone()).orElse("").trim();
        if (!phone.matches("^1\\d{10}$")) throw new BizException("请输入正确的授权手机号");
        String openid = (b.getWxOpenid() == null || b.getWxOpenid().isBlank())
                ? "mock_wx_" + phone : b.getWxOpenid().trim();

        GdMember m = memberService.getOne(new LambdaQueryWrapper<GdMember>().eq(GdMember::getPhone, phone));
        boolean isNew = false;
        if (m == null) {
            isNew = true;
            complianceService.check(b.getNickname());
            String randPwd = "Wx" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            m = createMember(phone, AuthController.ENCODER.encode(randPwd), b.getNickname(), 3, openid,
                    b.getInviteCode(), b.getChannelCode(), "wx", clientIp(req));
        } else {
            if (m.getStatus() == 1) throw new BizException("账号已停用，请联系客服");
            if (m.getWxOpenid() == null || m.getWxOpenid().isBlank()) {
                GdMember u = new GdMember();
                u.setId(m.getId());
                u.setWxOpenid(openid);
                memberService.updateById(u);
                m.setWxOpenid(openid);
            }
        }
        Map<String, Object> data = issue(m, b.isRememberMe(), isNew ? "微信手机号注册并登录" : "微信手机号登录");
        data.put("isNew", isNew);
        return R.ok(isNew ? "微信授权注册成功" : "微信授权登录成功", data);
    }

    private void verifySmsCode(String phone, String sms) {
        if (sms == null || !sms.matches("^\\d{6}$")) throw new BizException("请输入 6 位数字短信验证码");
        String cached = redisCache.getStr(SMS_CODE_KEY + phone);
        if (cached == null) throw new BizException("验证码已过期，请重新获取");
        if (!cached.equals(sms)) {
            long fails = redisCache.increment(SMS_FAIL_KEY + phone, 5, TimeUnit.MINUTES);
            if (fails >= SMS_MAX_RETRY) {
                redisCache.delete(SMS_CODE_KEY + phone);
                redisCache.delete(SMS_FAIL_KEY + phone);
                throw new BizException("短信验证码错误次数过多，已失效，请重新获取");
            }
            throw new BizException("短信验证码不正确，还可尝试 " + (SMS_MAX_RETRY - fails) + " 次");
        }
        redisCache.delete(SMS_CODE_KEY + phone);
        redisCache.delete(SMS_FAIL_KEY + phone);
    }

    private GdMember createMember(String phone, String encodedPwd, String nickname, int registerType, String wxOpenid,
                                  String inviteCode, String channelCode, String bindSource, String ip) {
        GdMember promoter = promoBizService.resolvePromoter(inviteCode, channelCode);
        GdMember m = new GdMember();
        m.setPhone(phone);
        m.setPassword(encodedPwd);
        m.setNickname(nickname == null || nickname.isBlank() ? "掼友" + phone.substring(7) : nickname.trim());
        m.setInviteCode(memberBizService.newInviteCode());
        m.setInviterId(promoter == null ? null : promoter.getId());
        m.setRegisterType(registerType);
        m.setPrivacyFlags(PrivacyService.DEFAULT_FLAGS);
        m.setWxOpenid(wxOpenid);
        m.setRankLevel(1);
        m.setPoints(0);
        m.setBeans(0);
        m.setMatchCount(0);
        m.setStatus(0);
        m.setGender(2);
        memberService.save(m);
        // 注册新人券（沿用现有发券规则）
        couponBizService.issueByScene(CouponBizService.SCENE_REGISTER, m.getId(), CouponBizService.SOURCE_REGISTER);
        if (promoter != null) {
            couponBizService.issueByScene(CouponBizService.SCENE_INVITEE, m.getId(), CouponBizService.SOURCE_INVITE);
            promoBizService.bindOnRegister(m.getId(), inviteCode, channelCode, bindSource, ip);
        }
        return m;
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

    /** 修改/设置密码：支持原密码校验，也支持免密用户凭短信验证码直接设置 */
    @PutMapping("/password")
    public R<Void> password(@RequestBody PwdChangeBody b) {
        LoginUser lu = SecurityUtils.required();
        GdMember m = memberService.getById(lu.getUserId());
        if (m == null) throw new BizException(401, "会员不存在");
        if (b.getSmsCode() != null && !b.getSmsCode().isBlank()) {
            verifySmsCode(m.getPhone(), b.getSmsCode().trim());
        } else {
            if (b.getOldPassword() == null || !AuthController.ENCODER.matches(b.getOldPassword(), m.getPassword()))
                throw new BizException("原密码错误（免密注册用户可使用短信验证码重置）");
        }
        AuthController.checkPassword(b.getNewPassword());
        GdMember u = new GdMember();
        u.setId(m.getId());
        u.setPassword(AuthController.ENCODER.encode(b.getNewPassword()));
        memberService.updateById(u);
        tokenService.removeByUser(LoginUser.TYPE_APP, m.getId());
        return R.okMsg("密码修改成功，请重新登录");
    }
}
