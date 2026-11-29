package com.guandan.biz.service;

import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 合规校验：棋牌类目严禁涉及现金提现、赌博性质字眼。用户发布内容统一经过敏感词过滤。
 * 敏感词在“参数配置 gd.compliance.words”中维护，逗号分隔。
 */
@Service
@RequiredArgsConstructor
public class ComplianceService {
    private static final String DEFAULT = "赌,博彩,下注,押注,赌注,筹码,提现,返现,现金,彩金,赢钱,输钱,抽水,庄家,上分,下分,番数换钱";
    private final ConfigService configService;

    public void check(String... texts) {
        String words = configService.get("gd.compliance.words", DEFAULT);
        for (String t : texts) {
            if (t == null || t.isBlank()) continue;
            for (String w : words.split("[,，]")) {
                w = w.trim();
                if (!w.isEmpty() && t.contains(w)) throw new BizException("内容包含违规词“" + w + "”，本平台仅提供竞技、积分、段位服务，请修改后再提交");
            }
        }
    }
}
