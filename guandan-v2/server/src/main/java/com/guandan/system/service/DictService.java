package com.guandan.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.utils.RedisCache;
import com.guandan.system.entity.SysDictData;
import com.guandan.system.mapper.SysDictDataMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

/** 字典读取（Redis 缓存） */
@Service
@RequiredArgsConstructor
public class DictService {
    private static final String KEY = "sys:dict:";
    private final SysDictDataMapper mapper;
    private final RedisCache redisCache;
    private final ObjectMapper objectMapper;

    public List<SysDictData> getByType(String type) {
        try {
            String json = redisCache.getStr(KEY + type);
            if (json != null) return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ignored) { }
        List<SysDictData> list = mapper.selectList(new LambdaQueryWrapper<SysDictData>()
                .eq(SysDictData::getDictType, type).eq(SysDictData::getStatus, 0).orderByAsc(SysDictData::getSort));
        try { redisCache.set(KEY + type, list, 1, TimeUnit.DAYS); } catch (Exception ignored) { }
        return list;
    }

    public Map<String, List<SysDictData>> getByTypes(Collection<String> types) {
        Map<String, List<SysDictData>> m = new LinkedHashMap<>();
        for (String t : types) m.put(t, getByType(t));
        return m;
    }

    public String labelOf(String type, String value) {
        for (SysDictData d : getByType(type)) if (d.getDictValue().equals(value)) return d.getDictLabel();
        return value;
    }

    public String valueOf(String type, String label) {
        for (SysDictData d : getByType(type)) if (d.getDictLabel().equals(label) || d.getDictValue().equals(label)) return d.getDictValue();
        return label;
    }

    public void evict(String type) { try { redisCache.delete(KEY + type); } catch (Exception ignored) { } }
    public void evictAll() { try { redisCache.delete(redisCache.keys(KEY + "*")); } catch (Exception ignored) { } }
}
