package com.guandan.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.utils.RedisCache;
import com.guandan.system.entity.SysConfig;
import com.guandan.system.mapper.SysConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/** 参数配置读取（Redis 缓存 + 数据库） */
@Service
@RequiredArgsConstructor
public class ConfigService {
    private static final String KEY = "sys:config:";
    private final SysConfigMapper mapper;
    private final RedisCache redisCache;

    public String get(String key, String def) {
        try {
            String v = redisCache.getStr(KEY + key);
            if (v != null) return v;
        } catch (Exception ignored) { }
        SysConfig c = mapper.selectOne(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, key).last("limit 1"));
        String v = c == null ? def : c.getConfigValue();
        if (c != null) {
            try { redisCache.set(KEY + key, v, 1, TimeUnit.DAYS); } catch (Exception ignored) { }
        }
        return v;
    }

    public long getLong(String key, long def) {
        try { return Long.parseLong(get(key, String.valueOf(def)).trim()); } catch (Exception e) { return def; }
    }

    public boolean getBool(String key, boolean def) {
        String v = get(key, String.valueOf(def));
        return "true".equalsIgnoreCase(v) || "1".equals(v) || "是".equals(v);
    }

    public void evict(String key) { try { redisCache.delete(KEY + key); } catch (Exception ignored) { } }

    public void evictAll() { try { redisCache.delete(redisCache.keys(KEY + "*")); } catch (Exception ignored) { } }
}
