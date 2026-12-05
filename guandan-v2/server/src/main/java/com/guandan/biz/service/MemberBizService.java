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
    private final com.guandan.system.service.ConfigService configService;
    private final NotifyService notifyService;
    private static final String[] RANK_NAMES = {"", "新手", "青铜", "白银", "黄金", "铂金", "钻石", "大师", "宗师"};

    /** 段位积分门槛（下标 0 对应段位 1），参数 gd.rank.thresholds */
    public int[] rankSteps() {
        String v = configService.get("gd.rank.thresholds", "0,100,300,600,1000,1600,2400,3500");
        try {
            int[] r = java.util.Arrays.stream(v.split(",")).map(String::trim).mapToInt(Integer::parseInt).toArray();
            if (r.length == 8) return r;
        } catch (Exception ignored) { }
        return new int[]{0, 100, 300, 600, 1000, 1600, 2400, 3500};
    }

    public int levelOf(int points) {
        int[] st = rankSteps();
        int lv = 1;
        for (int i = 0; i < st.length; i++) if (points >= st[i]) lv = i + 1;
        return lv;
    }

    /** 赛事成绩、约局战绩带来的积分达到门槛时自动晋级（只升不降，降级由后台人工调整） */
    private void autoUpgrade(GdMember m, int after, int source, String remark) {
        if (source != POINT_EVENT && source != POINT_MATCH) return;
        if (configService.getLong("gd.rank.autoUpgrade", 1) != 1) return;
        int cur = m.getRankLevel() == null ? 1 : m.getRankLevel();
        int lv = levelOf(after);
        if (lv <= cur) return;
        changeRank(m.getId(), lv, "积分达到 " + after + "，自动晋级（" + remark + "）");
        notifyService.send(m.getId(), NotifyService.TYPE_SYSTEM, "段位晋级", "恭喜！" + remark + "后积分达到 " + after + "，段位由「"
                + RANK_NAMES[cur] + "」晋级为「" + RANK_NAMES[lv] + "」", null, false);
    }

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
        autoUpgrade(m, after, source, remark);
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
