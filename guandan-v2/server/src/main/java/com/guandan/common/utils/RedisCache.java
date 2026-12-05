package com.guandan.common.utils;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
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

    private static final int MAX_LOCAL_ENTRIES = 10_000;
    private static final long PROBE_INTERVAL_MS = 30_000L;

    private record Entry(String value, long expireAt) {
        boolean expired() { return expireAt > 0 && expireAt < System.currentTimeMillis(); }
    }
    private final Map<String, Entry> local = new ConcurrentHashMap<>();
    private volatile boolean degraded = false;
    private final AtomicLong nextProbe = new AtomicLong(0);

    /** 当前是否处于本地缓存降级模式 */
    public boolean isDegraded() { return degraded; }
    public int localSize() { local.values().removeIf(Entry::expired); return local.size(); }

    private void markRecovered() {
        degraded = false;
        local.clear(); // 清理降级期间的陈旧本地缓存
        log.warn("Redis 已恢复，缓存切回 Redis 并清空降级本地缓存");
    }

    private void localPut(String key, Entry entry) {
        if (local.size() >= MAX_LOCAL_ENTRIES && !local.containsKey(key)) {
            local.values().removeIf(Entry::expired);
            if (local.size() >= MAX_LOCAL_ENTRIES) {
                int removeTarget = Math.max(1, MAX_LOCAL_ENTRIES / 10);
                Iterator<String> it = local.keySet().iterator();
                while (it.hasNext() && removeTarget-- > 0) { it.next(); it.remove(); }
            }
        }
        local.put(key, entry);
    }

    private <T> T exec(Supplier<T> onRedis, Supplier<T> onLocal) {
        if (degraded) {
            long now = System.currentTimeMillis();
            long due = nextProbe.get();
            if (now >= due && nextProbe.compareAndSet(due, now + PROBE_INTERVAL_MS)) {
                if (rawPing()) markRecovered();
            }
        }
        if (!degraded) {
            try { return onRedis.get(); }
            catch (RuntimeException e) {
                if (!isConnectionError(e)) throw e;
                degraded = true;
                nextProbe.set(System.currentTimeMillis() + PROBE_INTERVAL_MS);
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
             () -> { localPut(key, new Entry(v, System.currentTimeMillis() + unit.toMillis(timeout))); return null; });
    }
    public void set(String key, Object value) {
        String v = toJson(value);
        exec(() -> { redis.opsForValue().set(key, v); return null; }, () -> { localPut(key, new Entry(v, 0)); return null; });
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
        return exec(() -> redis.execute((org.springframework.data.redis.core.RedisCallback<Set<String>>) conn -> {
            Set<String> out = new HashSet<>();
            ScanOptions opts = ScanOptions.scanOptions().match(pattern).count(500).build();
            try (Cursor<byte[]> cursor = conn.keyCommands().scan(opts)) {
                while (cursor.hasNext()) {
                    out.add(new String(cursor.next(), StandardCharsets.UTF_8));
                }
            }
            return out;
        }), () -> {
            Pattern p = Pattern.compile(Pattern.quote(pattern).replace("*", "\\E.*\\Q"));
            Set<String> s = new HashSet<>();
            local.forEach((k, e) -> { if (!e.expired() && p.matcher(k).matches()) s.add(k); });
            return s;
        });
    }
    private static final org.springframework.data.redis.core.script.DefaultRedisScript<Long> INCR_EXPIRE_LUA =
            new org.springframework.data.redis.core.script.DefaultRedisScript<>(
                    "local v = redis.call('INCR', KEYS[1]); redis.call('PEXPIRE', KEYS[1], ARGV[1]); return v;",
                    Long.class);

    public long increment(String key, long timeout, TimeUnit unit) {
        long ms = Math.max(1L, unit.toMillis(timeout));
        return exec(() -> {
            Long v = redis.execute(INCR_EXPIRE_LUA, Collections.singletonList(key), String.valueOf(ms));
            return v == null ? 0L : v;
        }, () -> {
            Entry old = localGet(key);
            long n = (old == null ? 0 : Long.parseLong(old.value())) + 1;
            localPut(key, new Entry(String.valueOf(n), System.currentTimeMillis() + ms));
            return n;
        });
    }
    public boolean expire(String key, long timeout, TimeUnit unit) {
        return exec(() -> Boolean.TRUE.equals(redis.expire(key, timeout, unit)), () -> {
            Entry e = localGet(key);
            if (e == null) return false;
            localPut(key, new Entry(e.value(), System.currentTimeMillis() + unit.toMillis(timeout)));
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
        if (ok && degraded) markRecovered();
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
