package com.guandan.common.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * Redis 缓存工具（JSON 序列化）。
 * <p>容灾：Redis 不可达时自动降级到本地 TTL 缓存（单实例可用，会话/验证码不丢失服务），
 * 每 30 秒探测一次，Redis 恢复后自动切回。降级状态由服务监控展示。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisCache {
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    private record Entry(String value, long expireAt) {
        boolean expired() { return expireAt > 0 && expireAt < System.currentTimeMillis(); }
    }
    private final Map<String, Entry> local = new ConcurrentHashMap<>();
    private volatile boolean degraded = false;
    private volatile long nextProbe = 0;

    /** 当前是否处于本地缓存降级模式 */
    public boolean isDegraded() { return degraded; }
    public int localSize() { local.values().removeIf(Entry::expired); return local.size(); }

    private <T> T exec(Supplier<T> onRedis, Supplier<T> onLocal) {
        if (degraded && System.currentTimeMillis() >= nextProbe) {
            if (rawPing()) { degraded = false; log.warn("Redis 已恢复，缓存切回 Redis"); }
            else nextProbe = System.currentTimeMillis() + 30_000;
        }
        if (!degraded) {
            try { return onRedis.get(); }
            catch (RuntimeException e) {
                if (!isConnectionError(e)) throw e;
                degraded = true;
                nextProbe = System.currentTimeMillis() + 30_000;
                log.error("Redis 不可达，已自动降级为本地缓存：{}", e.getMessage());
            }
        }
        return onLocal.get();
    }

    private static boolean isConnectionError(Throwable e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            String n = t.getClass().getName();
            if (n.contains("Connection") || n.contains("Timeout") || n.contains("RedisSystemException") || n.contains("PoolException")) return true;
        }
        return false;
    }

    private Entry localGet(String key) {
        Entry e = local.get(key);
        if (e != null && e.expired()) { local.remove(key); return null; }
        return e;
    }

    public void set(String key, Object value, long timeout, TimeUnit unit) {
        String v = toJson(value);
        exec(() -> { redis.opsForValue().set(key, v, timeout, unit); return null; },
             () -> { local.put(key, new Entry(v, System.currentTimeMillis() + unit.toMillis(timeout))); return null; });
    }
    public void set(String key, Object value) {
        String v = toJson(value);
        exec(() -> { redis.opsForValue().set(key, v); return null; }, () -> { local.put(key, new Entry(v, 0)); return null; });
    }

    public <T> T get(String key, Class<T> cls) {
        String v = getStr(key);
        if (v == null) return null;
        try { return cls == String.class ? cls.cast(v) : objectMapper.readValue(v, cls); }
        catch (Exception e) { return null; }
    }
    public String getStr(String key) {
        return exec(() -> redis.opsForValue().get(key), () -> { Entry e = localGet(key); return e == null ? null : e.value(); });
    }
    public boolean delete(String key) {
        return exec(() -> Boolean.TRUE.equals(redis.delete(key)), () -> local.remove(key) != null);
    }
    public long delete(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) return 0;
        return exec(() -> { Long n = redis.delete(keys); return n == null ? 0L : n; },
                    () -> keys.stream().filter(k -> local.remove(k) != null).count());
    }
    public Set<String> keys(String pattern) {
        return exec(() -> redis.keys(pattern), () -> {
            Pattern p = Pattern.compile(Pattern.quote(pattern).replace("*", "\\E.*\\Q"));
            Set<String> s = new HashSet<>();
            local.forEach((k, e) -> { if (!e.expired() && p.matcher(k).matches()) s.add(k); });
            return s;
        });
    }
    public long increment(String key, long timeout, TimeUnit unit) {
        return exec(() -> {
            Long v = redis.opsForValue().increment(key);
            redis.expire(key, timeout, unit);
            return v == null ? 0L : v;
        }, () -> {
            Entry old = localGet(key);
            long n = (old == null ? 0 : Long.parseLong(old.value())) + 1;
            local.put(key, new Entry(String.valueOf(n), System.currentTimeMillis() + unit.toMillis(timeout)));
            return n;
        });
    }
    public boolean expire(String key, long timeout, TimeUnit unit) {
        return exec(() -> Boolean.TRUE.equals(redis.expire(key, timeout, unit)), () -> {
            Entry e = localGet(key);
            if (e == null) return false;
            local.put(key, new Entry(e.value(), System.currentTimeMillis() + unit.toMillis(timeout)));
            return true;
        });
    }
    public long ttl(String key) {
        return exec(() -> { Long t = redis.getExpire(key, TimeUnit.SECONDS); return t == null ? -2L : t; }, () -> {
            Entry e = localGet(key);
            if (e == null) return -2L;
            return e.expireAt() == 0 ? -1L : Math.max(0, (e.expireAt() - System.currentTimeMillis()) / 1000);
        });
    }

    /** 直接探测 Redis 连通性（不受降级状态影响） */
    public boolean ping() {
        boolean ok = rawPing();
        if (ok && degraded) { degraded = false; log.warn("Redis 已恢复，缓存切回 Redis"); }
        return ok;
    }
    private boolean rawPing() {
        try (var c = redis.getConnectionFactory().getConnection()) { return "PONG".equalsIgnoreCase(c.ping()); }
        catch (Exception e) { return false; }
    }

    private String toJson(Object v) {
        if (v instanceof String s) return s;
        try { return objectMapper.writeValueAsString(v); } catch (Exception e) { throw new RuntimeException(e); }
    }
}
