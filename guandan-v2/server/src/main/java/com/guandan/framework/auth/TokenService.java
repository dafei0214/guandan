package com.guandan.framework.auth;

import com.guandan.common.utils.RedisCache;
import com.guandan.common.utils.ServletUtils;
import com.guandan.system.service.ConfigService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 令牌服务：Token 存储在 Redis，支持“记住登录 30 天”，并在剩余有效期不足 1/3 时自动续期
 */
@Service
@RequiredArgsConstructor
public class TokenService {
    public static final String HEADER = "Authorization";
    public static final String KEY_PREFIX = "login:token:";
    private static final long REMEMBER_MINUTES = 30L * 24 * 60;

    private final RedisCache redisCache;
    private final ConfigService configService;

    public String create(LoginUser user, boolean rememberMe) {
        String token = user.getUserType() + "_" + UUID.randomUUID().toString().replace("-", "");
        HttpServletRequest req = ServletUtils.request();
        String ua = req == null ? null : req.getHeader("User-Agent");
        user.setToken(token);
        user.setRememberMe(rememberMe);
        user.setLoginTime(System.currentTimeMillis());
        user.setIp(ServletUtils.ip(req));
        user.setBrowser(ServletUtils.browser(ua));
        user.setOs(ServletUtils.os(ua));
        refresh(user);
        return token;
    }

    public void refresh(LoginUser user) {
        long minutes = timeoutMinutes(user.isRememberMe());
        user.setExpireTime(System.currentTimeMillis() + minutes * 60_000);
        redisCache.set(KEY_PREFIX + user.getToken(), user, minutes, TimeUnit.MINUTES);
    }

    public LoginUser get(HttpServletRequest req) {
        String token = resolve(req);
        if (token == null) return null;
        LoginUser u = redisCache.get(KEY_PREFIX + token, LoginUser.class);
        if (u == null) return null;
        long total = timeoutMinutes(u.isRememberMe()) * 60_000;
        if (u.getExpireTime() - System.currentTimeMillis() < total / 3) refresh(u);
        return u;
    }

    public void remove(String token) { if (token != null) redisCache.delete(KEY_PREFIX + token); }

    public String resolve(HttpServletRequest req) {
        String h = req.getHeader(HEADER);
        if (h == null || h.isBlank()) return null;
        return h.startsWith("Bearer ") ? h.substring(7) : h;
    }

    private long timeoutMinutes(boolean remember) {
        if (remember) return REMEMBER_MINUTES;
        return configService.getLong("sys.session.timeout", 720L);
    }
}
