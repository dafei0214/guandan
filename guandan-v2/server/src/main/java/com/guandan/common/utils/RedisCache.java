package com.guandan.common.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** Redis 缓存工具（JSON 序列化） */
@Component
@RequiredArgsConstructor
public class RedisCache {
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public void set(String key, Object value, long timeout, TimeUnit unit) {
        redis.opsForValue().set(key, toJson(value), timeout, unit);
    }
    public void set(String key, Object value) { redis.opsForValue().set(key, toJson(value)); }

    public <T> T get(String key, Class<T> cls) {
        String v = redis.opsForValue().get(key);
        if (v == null) return null;
        try { return cls == String.class ? cls.cast(v) : objectMapper.readValue(v, cls); }
        catch (Exception e) { return null; }
    }
    public String getStr(String key) { return redis.opsForValue().get(key); }
    public boolean delete(String key) { return Boolean.TRUE.equals(redis.delete(key)); }
    public long delete(Collection<String> keys) { Long n = redis.delete(keys); return n == null ? 0 : n; }
    public Set<String> keys(String pattern) { return redis.keys(pattern); }
    public long increment(String key, long timeout, TimeUnit unit) {
        Long v = redis.opsForValue().increment(key);
        redis.expire(key, timeout, unit);
        return v == null ? 0 : v;
    }
    public boolean expire(String key, long timeout, TimeUnit unit) { return Boolean.TRUE.equals(redis.expire(key, timeout, unit)); }
    public long ttl(String key) { Long t = redis.getExpire(key, TimeUnit.SECONDS); return t == null ? -2 : t; }
    public boolean ping() {
        try { return "PONG".equalsIgnoreCase(redis.getConnectionFactory().getConnection().ping()); }
        catch (Exception e) { return false; }
    }

    private String toJson(Object v) {
        if (v instanceof String s) return s;
        try { return objectMapper.writeValueAsString(v); } catch (Exception e) { throw new RuntimeException(e); }
    }
}
