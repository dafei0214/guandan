package com.guandan.biz.service;

import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 模拟支付统一守卫（v2.8.1 P0-2 加固）：
 * 代码层默认关闭（false），仅在 sys_config 显式配置 gd.pay.mock=true 时允许演示模拟支付。
 * 生产环境接入微信支付 V3 后，只需将 gd.pay.mock 改为 false 即可一键锁定全部 7 个模拟支付入口。
 */
@Component
@RequiredArgsConstructor
public class PaymentGuard {
    private final ConfigService configService;

    public boolean isMockEnabled() {
        return configService.getBool("gd.pay.mock", false);
    }

    public void assertMockEnabled() {
        if (!isMockEnabled()) {
            throw new BizException("当前未开启模拟支付，请在微信小程序内完成正式支付");
        }
    }

    public void assertChannelAllowed(int channel) {
        if (channel != BalanceService.CH_MOCK && channel != BalanceService.CH_BALANCE) {
            throw new BizException("支付方式有误");
        }
        if (channel == BalanceService.CH_MOCK) {
            assertMockEnabled();
        }
    }
}
