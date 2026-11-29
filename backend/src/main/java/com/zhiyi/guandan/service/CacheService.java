package com.zhiyi.guandan.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * 统一缓存服务：生产启用 Redis，本地开发无外部 Redis 时自动优雅降级至内存TTL缓存
 */
@Service
public class CacheService {
    @Value("${app.redis.enabled:false}")
    private boolean redisEnabled;

    @Autowired(required = false)
    private StringRedisTemplate redisTemplate;

    private final Map<String, LocalEntry> localCache = new ConcurrentHashMap<>();

    public void set(String key, String value, long ttlSeconds) {
        if (redisEnabled && redisTemplate != null) {
            try {
                redisTemplate.opsForValue().set(key, value, ttlSeconds, TimeUnit.SECONDS);
                return;
            } catch (Exception ignored) {
            }
        }
        long expireAt = System.currentTimeMillis() + ttlSeconds * 1000L;
        localCache.put(key, new LocalEntry(value, expireAt));
    }

    public String get(String key) {
        if (redisEnabled && redisTemplate != null) {
            try {
                return redisTemplate.opsForValue().get(key);
            } catch (Exception ignored) {
            }
        }
        LocalEntry entry = localCache.get(key);
        if (entry == null) return null;
        if (System.currentTimeMillis() > entry.expireAt) {
            localCache.remove(key);
            return null;
        }
        return entry.value;
    }

    public void delete(String key) {
        if (redisEnabled && redisTemplate != null) {
            try {
                redisTemplate.delete(key);
            } catch (Exception ignored) {
            }
        }
        localCache.remove(key);
    }

    public boolean isRedisHealthy() {
        if (!redisEnabled || redisTemplate == null) return false;
        try {
            String pong = redisTemplate.getConnectionFactory().getConnection().ping();
            return "PONG".equalsIgnoreCase(pong);
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isRedisEnabled() {
        return redisEnabled;
    }

    public int localCacheSize() {
        long now = System.currentTimeMillis();
        localCache.entrySet().removeIf(e -> now > e.getValue().expireAt);
        return localCache.size();
    }

    private record LocalEntry(String value, long expireAt) {}
}
