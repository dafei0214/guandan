package com.guandan.biz.service;

import com.guandan.biz.entity.GdBase;
import com.guandan.biz.entity.GdMember;
import com.guandan.biz.mapper.GdBaseMapper;
import com.guandan.biz.mapper.GdMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/** 列表关联名称批量填充（会员昵称、基地名称） */
@Component
@RequiredArgsConstructor
public class NameHelper {
    private final GdMemberMapper memberMapper;
    private final GdBaseMapper baseMapper;

    public <T> void members(List<T> list, Function<T, Long> idGetter, BiConsumer<T, String> setter) {
        Set<Long> ids = list.stream().map(idGetter).filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) return;
        Map<Long, String> m = memberMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(GdMember::getId, x -> Optional.ofNullable(x.getNickname()).orElse(x.getPhone())));
        list.forEach(t -> setter.accept(t, m.get(idGetter.apply(t))));
    }

    public <T> void bases(List<T> list, Function<T, Long> idGetter, BiConsumer<T, String> setter) {
        Set<Long> ids = list.stream().map(idGetter).filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) return;
        Map<Long, String> m = baseMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(GdBase::getId, GdBase::getName));
        list.forEach(t -> { Long id = idGetter.apply(t); setter.accept(t, id == null ? "全部基地通用" : m.get(id)); });
    }
}
