package com.guandan.framework.auth;

import com.guandan.common.utils.RedisCache;
import com.guandan.common.utils.ServletUtils;
import com.guandan.system.service.ConfigService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;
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

    /** 生成不可逆的在线会话标识（SHA-256 前 32 位十六进制），避免向前端暴露明文 Bearer Token */
    public String sessionId(String token) {
        if (token == null || token.isBlank()) return "";
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(32);
            for (int i = 0; i < 16; i++) sb.append(String.format("%02x", d[i]));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    /** 脱敏展示 Token（仅留前缀与末 4 位） */
    public String maskToken(String token) {
        if (token == null || token.length() <= 10) return "****";
        return token.substring(0, 6) + "****" + token.substring(token.length() - 4);
    }

    /** 按不可逆 sessionId 强制注销会话 */
    public boolean removeBySessionId(String sid) {
        if (sid == null || sid.isBlank()) return false;
        Set<String> keys = redisCache.keys(KEY_PREFIX + "*");
        if (keys == null) return false;
        for (String k : keys) {
            String raw = k.substring(KEY_PREFIX.length());
            if (sid.equals(sessionId(raw))) {
                redisCache.delete(k);
                return true;
            }
        }
        return false;
    }

    /** 注销指定用户的全部活跃会话（用于停用、重置密码、删除、角色变更） */
    public int removeByUser(String userType, Long userId) {
        if (userType == null || userId == null) return 0;
        Set<String> keys = redisCache.keys(KEY_PREFIX + userType + "_*");
        if (keys == null) return 0;
        int n = 0;
        for (String k : keys) {
            LoginUser u = redisCache.get(k, LoginUser.class);
            if (u != null && userType.equals(u.getUserType()) && userId.equals(u.getUserId())) {
                redisCache.delete(k);
                n++;
            }
        }
        return n;
    }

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
