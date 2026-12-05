package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/** 优惠券（免费券）发放与邀请裂变奖励 */
@Service
@RequiredArgsConstructor
public class CouponBizService {
    public static final int SCENE_INVITER = 1, SCENE_INVITEE = 2, SCENE_REGISTER = 3, SCENE_MANUAL = 4;
    public static final int SOURCE_INVITE = 1, SOURCE_REGISTER = 2, SOURCE_ADMIN = 3, SOURCE_BEAN = 4, SOURCE_ACTIVITY = 5, SOURCE_LIKE = 6;
    private final GdCouponTemplateMapper templateMapper;
    private final GdMemberCouponMapper couponMapper;
    private final GdInviteRecordMapper inviteMapper;
    private final NotifyService notifyService;
    private final ConfigService configService;

    /** 按模板发放一张券 */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberCoupon issue(Long templateId, Long memberId, int source) {
        GdCouponTemplate t = templateMapper.selectById(templateId);
        if (t == null || t.getStatus() != 0) throw new BizException("优惠券模板不存在或已停用");
        if (t.getTotalCount() != null && t.getTotalCount() >= 0) {
            int n = templateMapper.update(null, new LambdaUpdateWrapper<GdCouponTemplate>().eq(GdCouponTemplate::getId, templateId)
                    .apply("issued_count < total_count").setSql("issued_count = issued_count + 1"));
            if (n == 0) throw new BizException("优惠券【" + t.getName() + "】已发完");
        } else {
            templateMapper.update(null, new LambdaUpdateWrapper<GdCouponTemplate>().eq(GdCouponTemplate::getId, templateId).setSql("issued_count = issued_count + 1"));
        }
        GdMemberCoupon c = new GdMemberCoupon();
        c.setCouponCode("Q" + System.currentTimeMillis() % 100000000 + String.format("%04d", new Random().nextInt(10000)));
        c.setTemplateId(templateId);
        c.setCouponName(t.getName());
        c.setMemberId(memberId);
        c.setFreeTimes(t.getFreeTimes() == null ? 1 : t.getFreeTimes());
        c.setSource(source);
        c.setStatus(0);
        c.setBaseId(t.getBaseId());
        c.setExpireTime(LocalDateTime.now().plusDays(t.getValidDays() == null ? 30 : t.getValidDays()));
        couponMapper.insert(c);
        notifyService.send(memberId, NotifyService.TYPE_COUPON, "获得优惠券", "恭喜获得【" + t.getName() + "】，有效期至 "
                + c.getExpireTime().toLocalDate() + "，可到合作基地核销使用。", c.getId(), false);
        return c;
    }

    /** 按场景发放所有启用的模板（库存不足的跳过） */
    public int issueByScene(int scene, Long memberId, int source) {
        int n = 0;
        for (GdCouponTemplate t : templateMapper.selectList(new LambdaQueryWrapper<GdCouponTemplate>()
                .eq(GdCouponTemplate::getIssueScene, scene).eq(GdCouponTemplate::getStatus, 0))) {
            try { issue(t.getId(), memberId, source); n++; } catch (BizException ignored) { }
        }
        return n;
    }

    /** 邀请注册：双方获得免费券 */
    @Transactional(rollbackFor = Exception.class)
    public void inviteReward(Long inviterId, Long inviteeId) {
        GdInviteRecord r = new GdInviteRecord();
        r.setInviterId(inviterId);
        r.setInviteeId(inviteeId);
        long limit = configService.getLong("gd.invite.dailyLimit", 20);
        long today = inviteMapper.selectCount(new LambdaQueryWrapper<GdInviteRecord>().eq(GdInviteRecord::getInviterId, inviterId)
                .ge(GdInviteRecord::getCreateTime, LocalDateTime.now().toLocalDate().atStartOfDay()));
        if (today >= limit) {
            r.setRewardStatus(0);
            r.setRemark("超出每日邀请奖励上限，未发放");
        } else {
            int a = issueByScene(SCENE_INVITER, inviterId, SOURCE_INVITE);
            int b = issueByScene(SCENE_INVITEE, inviteeId, SOURCE_INVITE);
            r.setRewardStatus(a + b > 0 ? 1 : 0);
            r.setRemark("邀请人获券 " + a + " 张，被邀请人获券 " + b + " 张");
        }
        inviteMapper.insert(r);
    }

    /** 管理员批量手动发放 */
    @Transactional(rollbackFor = Exception.class)
    public int manualIssue(Long templateId, List<Long> memberIds) {
        int n = 0;
        for (Long id : memberIds) { issue(templateId, id, SOURCE_ADMIN); n++; }
        return n;
    }

    public String operator() { return SecurityUtils.get() == null ? "system" : SecurityUtils.get().getNickname(); }
}
