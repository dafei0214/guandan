package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** 约搭子：发起、报名、退出、取消、满员通知 */
@Service
@RequiredArgsConstructor
public class MatchBizService {
    public static final int RECRUITING = 0, FULL = 1, ENDED = 2, CANCELED = 3;
    private static final DateTimeFormatter F = DateTimeFormatter.ofPattern("MM月dd日 HH:mm");
    private final GdMatchMapper matchMapper;
    private final GdMatchMemberMapper mmMapper;
    private final GdBaseMapper baseMapper;
    private final GdMemberMapper memberMapper;
    private final ComplianceService complianceService;
    private final NotifyService notifyService;
    private final CreditService creditService;
    private final GdTableBookingMapper bookingMapper;

    @Transactional(rollbackFor = Exception.class)
    public GdMatch create(GdMatch m, Long creatorId) {
        complianceService.check(m.getTitle(), m.getDescription());
        if (creatorId != null) creditService.checkCreate(creatorId);
        if (m.getBaseId() == null || baseMapper.selectById(m.getBaseId()) == null) throw new BizException("请选择约局基地");
        if (m.getStartTime() == null || m.getStartTime().isBefore(LocalDateTime.now())) throw new BizException("开局时间需晚于当前时间");
        if (m.getMaxPlayers() == null) m.setMaxPlayers(4);
        if (m.getMaxPlayers() < 2 || m.getMaxPlayers() > 16) throw new BizException("人数需在 2-16 人之间");
        if (m.getDuration() == null) m.setDuration(3);
        if (m.getTitle() == null || m.getTitle().isBlank()) m.setTitle("掼蛋约局");
        if (m.getMatchScene() == null || m.getMatchScene() < 1 || m.getMatchScene() > 3) m.setMatchScene(2);
        if (m.getFeeSplitMode() == null || m.getFeeSplitMode() < 1 || m.getFeeSplitMode() > 3) m.setFeeSplitMode(1);
        if (m.getMinRank() == null || m.getMinRank() < 0) m.setMinRank(0);
        if (m.getMaxRank() == null || m.getMaxRank() < 0) m.setMaxRank(0);
        if (m.getMaxRank() > 0 && m.getMinRank() > m.getMaxRank()) throw new BizException("最低等级不能高于最高等级");
        if (m.getMinPlayers() == null || m.getMinPlayers() < 2) m.setMinPlayers(Math.min(4, m.getMaxPlayers()));
        if (m.getMinPlayers() > m.getMaxPlayers()) m.setMinPlayers(m.getMaxPlayers());
        if (m.getAutoCancelHours() == null || m.getAutoCancelHours() < 0) m.setAutoCancelHours(2);
        m.setRecapSent(0);
        m.setId(null);
        m.setCreatorId(creatorId);
        m.setJoinedCount(0);
        m.setStatus(RECRUITING);
        m.setFullNotified(0);
        matchMapper.insert(m);
        if (creatorId != null) join(m.getId(), creatorId, m.getSubscribe());
        return m;
    }

    @Transactional(rollbackFor = Exception.class)
    public void join(Long matchId, Long memberId) { join(matchId, memberId, 1); }

    /** @param subscribe 是否授权接收“人满成局”微信订阅消息（小程序端由 wx.requestSubscribeMessage 获得授权） */
    @Transactional(rollbackFor = Exception.class)
    public void join(Long matchId, Long memberId, Integer subscribe) {
        int sub = subscribe == null || subscribe != 0 ? 1 : 0;
        GdMatch m = matchMapper.selectById(matchId);
        if (m == null) throw new BizException("约局不存在");
        if (m.getStatus() != RECRUITING) throw new BizException("该约局已停止报名");
        if (m.getStartTime().isBefore(LocalDateTime.now())) throw new BizException("约局已开始，无法报名");
        if (!memberId.equals(m.getCreatorId())) creditService.checkJoin(memberId);
        GdMember mem = memberMapper.selectById(memberId);
        int lv = mem.getRankLevel() == null ? 1 : mem.getRankLevel();
        if (m.getLevelLimit() != null && m.getLevelLimit() > 0 && lv < m.getLevelLimit())
            throw new BizException("您的等级未达到该约局要求");
        if (!memberId.equals(m.getCreatorId())) {
            if (m.getMinRank() != null && m.getMinRank() > 0 && lv < m.getMinRank())
                throw new BizException("该约局限定 GB-GP " + m.getMinRank() + " 级及以上参与（您当前为 " + lv + " 级）");
            if (m.getMaxRank() != null && m.getMaxRank() > 0 && lv > m.getMaxRank())
                throw new BizException("该约局限定 GB-GP " + m.getMaxRank() + " 级及以下参与，避免水平悬殊（您当前为 " + lv + " 级）");
        }
        GdMatchMember exist = mmMapper.selectOne(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, matchId)
                .eq(GdMatchMember::getMemberId, memberId).last("limit 1"));
        if (exist != null && exist.getStatus() == 0) throw new BizException("您已报名该约局");
        int n = matchMapper.update(null, new LambdaUpdateWrapper<GdMatch>().eq(GdMatch::getId, matchId).eq(GdMatch::getStatus, RECRUITING)
                .apply("joined_count < max_players").setSql("joined_count = joined_count + 1"));
        if (n == 0) throw new BizException("手慢了，约局已满员");
        if (exist != null) {
            exist.setStatus(0);
            exist.setSubscribe(sub);
            mmMapper.updateById(exist);
        } else {
            GdMatchMember mm = new GdMatchMember();
            mm.setMatchId(matchId);
            mm.setMemberId(memberId);
            mm.setStatus(0);
            mm.setSubscribe(sub);
            mmMapper.insert(mm);
        }
        GdMatch after = matchMapper.selectById(matchId);
        if (after.getJoinedCount() >= after.getMaxPlayers()) {
            GdMatch u = new GdMatch();
            u.setId(matchId);
            u.setStatus(FULL);
            u.setFullNotified(1);
            matchMapper.updateById(u);
            notifyFull(after);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void quit(Long matchId, Long memberId) {
        GdMatch m = matchMapper.selectById(matchId);
        if (m == null) throw new BizException("约局不存在");
        if (m.getStatus() == ENDED || m.getStatus() == CANCELED) throw new BizException("约局已结束");
        if (memberId.equals(m.getCreatorId())) throw new BizException("发起人不能退出，可选择取消约局");
        int n = mmMapper.update(null, new LambdaUpdateWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, matchId)
                .eq(GdMatchMember::getMemberId, memberId).eq(GdMatchMember::getStatus, 0).set(GdMatchMember::getStatus, 1));
        if (n == 0) throw new BizException("您未报名该约局");
        matchMapper.update(null, new LambdaUpdateWrapper<GdMatch>().eq(GdMatch::getId, matchId)
                .setSql("joined_count = GREATEST(joined_count - 1, 0)").set(GdMatch::getStatus, RECRUITING));
        creditService.onQuit(m, memberId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long matchId, Long operatorMemberId, String reason) {
        GdMatch m = matchMapper.selectById(matchId);
        if (m == null) throw new BizException("约局不存在");
        if (operatorMemberId != null && !operatorMemberId.equals(m.getCreatorId())) throw new BizException("只有发起人可以取消约局");
        if (m.getStatus() == ENDED || m.getStatus() == CANCELED) throw new BizException("约局已结束");
        GdMatch u = new GdMatch();
        u.setId(matchId);
        u.setStatus(CANCELED);
        matchMapper.updateById(u);
        bookingMapper.update(null, new LambdaUpdateWrapper<GdTableBooking>().eq(GdTableBooking::getMatchId, matchId).eq(GdTableBooking::getStatus, 0)
                .set(GdTableBooking::getStatus, 2).set(GdTableBooking::getCancelReason, "约局取消，自动释放牌桌"));
        for (Long mid : players(matchId)) {
            if (mid.equals(operatorMemberId)) continue;
            notifyService.send(mid, NotifyService.TYPE_MATCH_FULL, "约局已取消",
                    "您报名的【" + m.getTitle() + "】（" + m.getStartTime().format(F) + "）已取消" + (reason == null ? "" : "：" + reason), matchId, true);
        }
    }

    public List<Long> players(Long matchId) {
        return mmMapper.selectList(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, matchId).eq(GdMatchMember::getStatus, 0))
                .stream().map(GdMatchMember::getMemberId).toList();
    }

    /** 满员通知：微信订阅消息 + 站内消息，通知发起人和全部参与者 */
    private void notifyFull(GdMatch m) {
        GdBase b = baseMapper.selectById(m.getBaseId());
        String content = "【" + m.getTitle() + "】已满员！时间：" + m.getStartTime().format(F) + "，地点：" + (b == null ? "-" : b.getName() + "（" + b.getAddress() + "）") + "，请准时到场。";
        // 站内消息通知全部参与者；微信订阅消息仅推送给已授权订阅的成员
        for (GdMatchMember mm : mmMapper.selectList(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, m.getId()).eq(GdMatchMember::getStatus, 0)))
            notifyService.send(mm.getMemberId(), NotifyService.TYPE_MATCH_FULL, "约局满员通知", content, m.getId(), !Integer.valueOf(0).equals(mm.getSubscribe()));
    }
}
