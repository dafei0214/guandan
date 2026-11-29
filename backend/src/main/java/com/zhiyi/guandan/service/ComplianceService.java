package com.zhiyi.guandan.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiyi.guandan.common.BusinessException;
import com.zhiyi.guandan.entity.sys.SysConfig;
import com.zhiyi.guandan.mapper.SysConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 微信棋牌/掼蛋绿色合规校验服务：拦截所有现金提现与涉赌表述
 */
@Service
@RequiredArgsConstructor
public class ComplianceService {
    private final SysConfigMapper configMapper;

    public void validateGreenText(String... texts) {
        String enabled = getConfig("compliance.word_filter.enabled", "true");
        if (!"true".equalsIgnoreCase(enabled)) {
            return;
        }
        String wordsStr = getConfig("compliance.forbidden_words",
                "赌博,提现,下注,筹码,彩金,返现,抽水,赢钱,赌资,房卡交易");
        String[] forbidden = wordsStr.split("[,，]");
        for (String t : texts) {
            if (t == null || t.isBlank()) continue;
            for (String w : forbidden) {
                String kw = w.trim();
                if (!kw.isEmpty() && t.contains(kw)) {
                    throw new BusinessException("合规拦截：平台严格遵守微信绿色智力竞技规范，禁止包含违规词「" + kw + "」");
                }
            }
        }
    }

    public String getConfig(String key, String defaultVal) {
        SysConfig cfg = configMapper.selectOne(
                new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, key));
        return (cfg != null && cfg.getConfigValue() != null) ? cfg.getConfigValue() : defaultVal;
    }

    public int getIntConfig(String key, int defaultVal) {
        try {
            return Integer.parseInt(getConfig(key, String.valueOf(defaultVal)));
        } catch (Exception e) {
            return defaultVal;
        }
    }
}
