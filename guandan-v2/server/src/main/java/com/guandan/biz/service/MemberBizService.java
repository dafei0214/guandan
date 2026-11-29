package com.guandan.biz.service;

import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;

/** 会员积分、段位等核心操作 */
@Service
@RequiredArgsConstructor
public class MemberBizService {
    public static final int POINT_EVENT = 1, POINT_ADJUST = 2, POINT_MATCH = 3, POINT_REVERT = 4;
    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RND = new SecureRandom();
    private final GdMemberMapper memberMapper;
    private final GdPointLogMapper pointLogMapper;
    private final GdRankLogMapper rankLogMapper;

    @Transactional(rollbackFor = Exception.class)
    public int addPoints(Long memberId, int delta, int source, Long bizId, String remark) {
        GdMember m = memberMapper.selectById(memberId);
        if (m == null) throw new BizException("会员不存在：" + memberId);
        int after = Math.max(0, (m.getPoints() == null ? 0 : m.getPoints()) + delta);
        GdMember upd = new GdMember();
        upd.setId(memberId);
        upd.setPoints(after);
        memberMapper.updateById(upd);
        GdPointLog l = new GdPointLog();
        l.setMemberId(memberId);
        l.setChangePoints(delta);
        l.setAfterPoints(after);
        l.setSourceType(source);
        l.setBizId(bizId);
        l.setRemark(remark);
        pointLogMapper.insert(l);
        return after;
    }

    @Transactional(rollbackFor = Exception.class)
    public void changeRank(Long memberId, Integer level, String remark) {
        GdMember m = memberMapper.selectById(memberId);
        if (m == null) throw new BizException("会员不存在");
        if (level == null || level.equals(m.getRankLevel())) return;
        GdRankLog l = new GdRankLog();
        l.setMemberId(memberId);
        l.setBeforeLevel(m.getRankLevel());
        l.setAfterLevel(level);
        l.setRemark(remark);
        rankLogMapper.insert(l);
        GdMember upd = new GdMember();
        upd.setId(memberId);
        upd.setRankLevel(level);
        memberMapper.updateById(upd);
    }

    public String newInviteCode() {
        for (int i = 0; i < 10; i++) {
            StringBuilder sb = new StringBuilder();
            for (int j = 0; j < 6; j++) sb.append(CHARS.charAt(RND.nextInt(CHARS.length())));
            String c = sb.toString();
            if (memberMapper.selectCount(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<GdMember>().eq(GdMember::getInviteCode, c)) == 0) return c;
        }
        throw new BizException("邀请码生成失败，请重试");
    }
}
