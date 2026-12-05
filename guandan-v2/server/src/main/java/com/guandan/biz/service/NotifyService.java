package com.guandan.biz.service;

import com.guandan.biz.entity.GdMessage;
import com.guandan.biz.mapper.GdMessageMapper;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 消息通知：写入站内消息，并调用“微信订阅消息”通道。
 * 当前为模拟通道（gd.wx.subscribe.enabled=false 时仅记录），接入小程序时替换 pushWx 实现为
 * 调用 https://api.weixin.qq.com/cgi-bin/message/subscribe/send 即可。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotifyService {
    public static final int TYPE_MATCH_FULL = 1, TYPE_AUDIT = 2, TYPE_SYSTEM = 3, TYPE_EVENT = 4, TYPE_COUPON = 5, TYPE_VERIFY = 6, TYPE_SOCIAL = 7, TYPE_ACTIVITY = 8;
    private final GdMessageMapper messageMapper;
    private final ConfigService configService;

    public void send(Long memberId, int type, String title, String content, Long bizId, boolean subscribe) {
        if (memberId == null) return;
        GdMessage m = new GdMessage();
        m.setMemberId(memberId);
        m.setMsgType(type);
        m.setTitle(title);
        m.setContent(content);
        m.setBizId(bizId);
        m.setReadFlag(0);
        m.setWxStatus(subscribe ? pushWx(memberId, title, content) : 0);
        messageMapper.insert(m);
    }

    /** @return 1已推送 2推送失败 3模拟推送 */
    private int pushWx(Long memberId, String title, String content) {
        if (!configService.getBool("gd.wx.subscribe.enabled", false)) {
            log.info("[订阅消息-模拟] member={} title={} content={}", memberId, title, content);
            return 3;
        }
        // 正式环境：根据会员 openid 与模板ID调用微信订阅消息接口
        return 1;
    }
}
