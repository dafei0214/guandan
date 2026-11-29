package com.guandan.job;

import lombok.Data;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** 服务组件健康状态（由健康检查任务刷新） */
@Component
public class HealthMonitor {
    private final Map<String, Item> items = new ConcurrentHashMap<>();
    private final LocalDateTime startTime = LocalDateTime.now();

    @Data
    public static class Item {
        private String name;
        private boolean up;
        private String message;
        private LocalDateTime lastCheck;
        private LocalDateTime lastDown;
        private int recoverCount;
        private int failCount;
    }

    public void report(String name, boolean up, String msg) {
        Item it = items.computeIfAbsent(name, k -> { Item i = new Item(); i.setName(k); i.setUp(true); return i; });
        if (!up) { it.setFailCount(it.getFailCount() + 1); it.setLastDown(LocalDateTime.now()); }
        else if (!it.isUp()) it.setRecoverCount(it.getRecoverCount() + 1);
        it.setUp(up);
        it.setMessage(msg);
        it.setLastCheck(LocalDateTime.now());
    }

    public void recovered(String name) {
        Item it = items.get(name);
        if (it != null) it.setRecoverCount(it.getRecoverCount() + 1);
    }

    public List<Item> all() {
        List<Item> l = new ArrayList<>(items.values());
        l.sort(Comparator.comparing(Item::getName));
        return l;
    }

    public LocalDateTime getStartTime() { return startTime; }
}
