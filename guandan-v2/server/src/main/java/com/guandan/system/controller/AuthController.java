package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.annotation.Log;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.common.utils.RedisCache;
import com.guandan.common.utils.ServletUtils;
import com.guandan.framework.auth.*;
import com.guandan.system.entity.SysUser;
import com.guandan.system.service.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** 后台登录认证 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    public static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();
    private final CaptchaService captchaService;
    private final TokenService tokenService;
    private final SysUserService userService;
    private final PermissionService permissionService;
    private final AsyncLogService asyncLogService;
    private final ConfigService configService;
    private final RedisCache redisCache;

    @Data
    public static class LoginBody {
        private String username;
        private String password;
        private String code;
        private String uuid;
        private boolean rememberMe;
    }

    @Data
    public static class PwdBody {
        private String oldPassword;
        private String newPassword;
    }

    @Anonymous
    @GetMapping("/captcha")
    public R<Map<String, String>> captcha() { return R.ok(captchaService.create()); }

    @Anonymous
    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody LoginBody body) {
        String username = Optional.ofNullable(body.getUsername()).orElse("").trim();
        try {
            if (configService.getBool("sys.login.captcha", true)) captchaService.verify(body.getUuid(), body.getCode());
            if (username.isEmpty() || body.getPassword() == null) throw new BizException("请输入账号和密码");
            String lockKey = "login:fail:admin:" + username;
            long maxRetry = configService.getLong("sys.login.maxRetry", 5);
            String fails = redisCache.getStr(lockKey);
            if (fails != null && Long.parseLong(fails) >= maxRetry)
                throw new BizException("密码错误次数过多，账号已锁定 " + configService.getLong("sys.login.lockMinutes", 10) + " 分钟");
            SysUser u = userService.getOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
            if (u == null || !ENCODER.matches(body.getPassword(), u.getPassword())) {
                long n = redisCache.increment(lockKey, configService.getLong("sys.login.lockMinutes", 10), TimeUnit.MINUTES);
                throw new BizException("账号或密码错误" + (n < maxRetry ? "，还可尝试 " + (maxRetry - n) + " 次" : ""));
            }
            if (u.getStatus() != null && u.getStatus() == 1) throw new BizException("账号已停用，请联系管理员");
            redisCache.delete(lockKey);

            LoginUser lu = new LoginUser();
            lu.setUserType(LoginUser.TYPE_ADMIN);
            lu.setUserId(u.getId());
            lu.setUsername(u.getUsername());
            lu.setNickname(u.getNickname());
            lu.setBaseId(u.getBaseId());
            lu.setRoles(permissionService.roleKeys(u.getId()));
            lu.setPerms(permissionService.perms(u.getId()));
            String token = tokenService.create(lu, body.isRememberMe());

            SysUser upd = new SysUser();
            upd.setId(u.getId());
            upd.setLoginIp(ServletUtils.ip());
            upd.setLoginTime(LocalDateTime.now());
            userService.updateById(upd);
            asyncLogService.loginLog(username, LoginUser.TYPE_ADMIN, true, body.isRememberMe() ? "登录成功（记住30天）" : "登录成功");
            Map<String, Object> r = new HashMap<>();
            r.put("token", token);
            r.put("expireTime", lu.getExpireTime());
            return R.ok(r);
        } catch (BizException e) {
            asyncLogService.loginLog(username.isEmpty() ? "未知" : username, LoginUser.TYPE_ADMIN, false, e.getMessage());
            throw e;
        }
    }

    @Anonymous
    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest req) {
        LoginUser u = SecurityUtils.get();
        if (u != null) {
            tokenService.remove(u.getToken());
            asyncLogService.loginLog(u.getUsername(), u.getUserType(), true, "退出登录");
        }
        return R.ok();
    }

    private LoginUser requireAdmin() {
        LoginUser lu = SecurityUtils.required();
        if (!LoginUser.TYPE_ADMIN.equals(lu.getUserType())) throw new BizException(401, "请使用管理员账号登录");
        return lu;
    }

    @GetMapping("/info")
    public R<Map<String, Object>> info() {
        LoginUser lu = requireAdmin();
        SysUser u = userService.getById(lu.getUserId());
        if (u == null) throw new BizException(401, "用户不存在");
        if (u.getStatus() != null && u.getStatus() == 1) {
            tokenService.removeByUser(LoginUser.TYPE_ADMIN, u.getId());
            throw new BizException(401, "账号已停用，请重新登录");
        }
        // 权限变更后实时刷新
        lu.setRoles(permissionService.roleKeys(u.getId()));
        lu.setPerms(permissionService.perms(u.getId()));
        tokenService.refresh(lu);
        Map<String, Object> r = new HashMap<>();
        r.put("user", u);
        r.put("roles", lu.getRoles());
        r.put("perms", lu.getPerms());
        return R.ok(r);
    }

    @GetMapping("/menus")
    public R<Object> menus() {
        LoginUser lu = requireAdmin();
        return R.ok(permissionService.routerTree(lu.getUserId()));
    }

    @PutMapping("/password")
    @Log(title = "个人中心", type = Log.BizType.UPDATE, saveParam = false)
    public R<Void> password(@RequestBody PwdBody body) {
        LoginUser lu = requireAdmin();
        SysUser u = userService.getById(lu.getUserId());
        if (u == null) throw new BizException(401, "用户不存在");
        if (body == null || body.getOldPassword() == null || !ENCODER.matches(body.getOldPassword(), u.getPassword()))
            throw new BizException("原密码错误");
        checkPassword(body.getNewPassword());
        if (body.getOldPassword().equals(body.getNewPassword())) throw new BizException("新密码不能与原密码相同");
        SysUser upd = new SysUser();
        upd.setId(u.getId());
        upd.setPassword(ENCODER.encode(body.getNewPassword()));
        userService.updateById(upd);
        tokenService.removeByUser(LoginUser.TYPE_ADMIN, u.getId());
        return R.okMsg("密码修改成功，请重新登录");
    }

    @PutMapping("/profile")
    @Log(title = "个人中心", type = Log.BizType.UPDATE)
    public R<Void> profile(@RequestBody SysUser body) {
        LoginUser lu = requireAdmin();
        SysUser exist = userService.getById(lu.getUserId());
        if (exist == null) throw new BizException(401, "用户不存在");
        SysUser upd = new SysUser();
        upd.setId(exist.getId());
        upd.setNickname(body.getNickname());
        upd.setPhone(body.getPhone());
        upd.setEmail(body.getEmail());
        upd.setAvatar(body.getAvatar());
        upd.setGender(body.getGender());
        userService.updateById(upd);
        return R.ok();
    }

    public static void checkPassword(String p) {
        if (p == null || p.length() < 6 || p.length() > 20) throw new BizException("密码长度需为 6-20 位");
        if (!p.matches(".*[A-Za-z].*") || !p.matches(".*\\d.*")) throw new BizException("密码需同时包含字母和数字");
    }
}
