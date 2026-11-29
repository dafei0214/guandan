package com.zhiyi.guandan.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {
    @Value("${app.jwt.secret}")
    private String secret;

    @Value("${app.jwt.default-expire-hours:12}")
    private long defaultExpireHours;

    @Value("${app.jwt.remember-expire-days:30}")
    private long rememberExpireDays;

    private SecretKey getKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public TokenPair generateToken(Long userId, String username, boolean rememberMe) {
        long ttlMs = rememberMe
                ? rememberExpireDays * 24L * 3600L * 1000L
                : defaultExpireHours * 3600L * 1000L;
        String jti = UUID.randomUUID().toString().replace("-", "");
        Date now = new Date();
        Date exp = new Date(now.getTime() + ttlMs);
        String token = Jwts.builder()
                .id(jti)
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("remember", rememberMe)
                .issuedAt(now)
                .expiration(exp)
                .signWith(getKey())
                .compact();
        return new TokenPair(token, jti, ttlMs / 1000L);
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public record TokenPair(String token, String jti, long expireSeconds) {}
}
