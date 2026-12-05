package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 约局信用体系：初始 100 分（上限 100）。
 * 发起人标记“未到场”扣分、开局前临时退出扣分、按时完成满员约局加分；
 * 信用分低于阈值限制发起或报名；被扣分可在 7 天内申诉，后台审核通过后退回。
 * 分值与阈值均可在“参数配置”中调整（gd.credit.*）。
 */
@Service
@RequiredArgsConstructor
public class CreditService {
    public static final int NO_SHOW = 1, LATE_QUIT = 2, COMPLETE = 3, RESTORE = 4, ADJUST = 5;
    public static final int S_VALID = 0, S_APPEALING = 1, S_APPROVED = 2, S_REJECTED = 3;
    public static final int FULL = 100;
    private final GdMemberMapper memberMapper;
    private final GdCreditLogMapper logMapper;
    private final GdMatchMapper matchMapper;
    private final GdMatchMemberMapper mmMapper;
    private final NotifyService notifyService;
    private final ConfigService configService;

    private int cfg(String key, int def) { return (int) configService.getLong(key, def); }

    public int score(Long memberId) {
        GdMember m = memberMapper.selectById(memberId);
        return m == null || m.getCreditScore() == null ? FULL : m.getCreditScore();
    }

    public Map<String, Object> rules() {
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("noShow", cfg("gd.credit.noShow", 10));
        r.put("lateQuit", cfg("gd.credit.lateQuit", 5));
        r.put("lateQuitHours", cfg("gd.credit.lateQuitHours", 2));
        r.put("complete", cfg("gd.credit.complete", 1));
        r.put("minCreate", cfg("gd.credit.minCreate", 80));
        r.put("minJoin", cfg("gd.credit.minJoin", 60));
        r.put("appealDays", cfg("gd.credit.appealDays", 7));
        r.put("markHours", cfg("gd.credit.markHours", 48));
        return r;
    }

    /** 变动信用分并记录 */
    @Transactional(rollbackFor = Exception.class)
    public GdCreditLog change(Long memberId, Long matchId, int type, int delta, String reason, Long reporterId) {
        if (memberMapper.selectById(memberId) == null) throw new BizException("会员不存在");
        memberMapper.update(null, new LambdaUpdateWrapper<GdMember>().eq(GdMember::getId, memberId)
                .setSql("credit_score = LEAST(" + FULL + ", GREATEST(0, IFNULL(credit_score, " + FULL + ") + (" + delta + ")))"));
        GdCreditLog l = new GdCreditLog();
        l.setMemberId(memberId); l.setMatchId(matchId); l.setCreditType(type); l.setChangeScore(delta);
        l.setAfterScore(score(memberId)); l.setReason(reason); l.setReporterId(reporterId); l.setStatus(S_VALID);
        logMapper.insert(l);
        return l;
    }

    private String hint(int score) {
        return "您当前信用分为 " + score + "。按时完成约局可逐步恢复；如有异议，可在“我的 → 信用分”中申诉";
    }

    public void checkCreate(Long memberId) {
        int s = score(memberId), min = cfg("gd.credit.minCreate", 80);
        if (s < min) throw new BizException("信用分低于 " + min + " 分暂不能发起约局。" + hint(s));
    }

    public void checkJoin(Long memberId) {
        int s = score(memberId), min = cfg("gd.credit.minJoin", 60);
        if (s < min) throw new BizException("信用分低于 " + min + " 分暂不能报名约局。" + hint(s));
    }

    /** 开局前临时退出扣分（距开局不足 gd.credit.lateQuitHours 小时） */
    public void onQuit(GdMatch m, Long memberId) {
        int hours = cfg("gd.credit.lateQuitHours", 2), d = cfg("gd.credit.lateQuit", 5);
        if (d <= 0 || m.getStartTime() == null) return;
        if (Duration.between(LocalDateTime.now(), m.getStartTime()).toMinutes() < hours * 60L) {
            GdCreditLog l = change(memberId, m.getId(), LATE_QUIT, -d, "开局前 " + hours + " 小时内退出约局【" + m.getTitle() + "】", memberId);
            notifyService.send(memberId, NotifyService.TYPE_MATCH_FULL, "信用分变动", "您在开局前临时退出【" + m.getTitle() + "】，信用分 -" + d + "。" + hint(l.getAfterScore()), m.getId(), false);
        }
    }

    /** 发起人标记到场情况：attend 1 已到场 / 2 未到场 */
    @Transactional(rollbackFor = Exception.class)
    public void markAttend(Long matchId, Long operatorId, Long memberId, int attend) {
        GdMatch m = matchMapper.selectById(matchId);
        if (m == null) throw new BizException("约局不存在");
        if (operatorId != null && !operatorId.equals(m.getCreatorId())) throw new BizException(403, "只有发起人可以标记到场情况");
        if (memberId.equals(m.getCreatorId())) throw new BizException("不能标记发起人自己");
        if (m.getStatus() == MatchBizService.CANCELED) throw new BizException("约局已取消");
        LocalDateTime now = LocalDateTime.now();
        if (operatorId != null) {
            if (now.isBefore(m.getStartTime())) throw new BizException("开局后才能标记到场情况");
            int hours = cfg("gd.credit.markHours", 48);
            if (now.isAfter(m.getStartTime().plusHours(hours))) throw new BizException("已超过开局后 " + hours + " 小时，不能再标记");
        }
        GdMatchMember mm = mmMapper.selectOne(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, matchId)
                .eq(GdMatchMember::getMemberId, memberId).eq(GdMatchMember::getStatus, 0).last("limit 1"));
        if (mm == null) throw new BizException("该会员未参加此约局");
        int old = mm.getAttend() == null ? 0 : mm.getAttend();
        if (old == attend) return;
        mm.setAttend(attend);
        mmMapper.updateById(mm);
        if (attend == 2) {
            int d = cfg("gd.credit.noShow", 10);
            GdCreditLog l = change(memberId, matchId, NO_SHOW, -d, "约局【" + m.getTitle() + "】未到场（发起人标记）", operatorId);
            notifyService.send(memberId, NotifyService.TYPE_MATCH_FULL, "爽约记录", "发起人标记您未参加【" + m.getTitle() + "】，信用分 -" + d + "。" + hint(l.getAfterScore()), matchId, true);
        } else if (old == 2) {
            GdCreditLog l = logMapper.selectOne(new LambdaQueryWrapper<GdCreditLog>().eq(GdCreditLog::getMemberId, memberId).eq(GdCreditLog::getMatchId, matchId)
                    .eq(GdCreditLog::getCreditType, NO_SHOW).in(GdCreditLog::getStatus, S_VALID, S_APPEALING).orderByDesc(GdCreditLog::getId).last("limit 1"));
            if (l != null) {
                l.setStatus(S_APPROVED); l.setHandleRemark("发起人更正为已到场"); l.setHandleTime(now);
                logMapper.updateById(l);
                change(memberId, matchId, RESTORE, -l.getChangeScore(), "发起人更正为已到场，退回扣分", operatorId);
            }
        }
    }

    /** 会员申诉 */
    @Transactional(rollbackFor = Exception.class)
    public void appeal(Long logId, Long memberId, String reason) {
        GdCreditLog l = logMapper.selectById(logId);
        if (l == null || !l.getMemberId().equals(memberId)) throw new BizException("记录不存在");
        if (l.getChangeScore() == null || l.getChangeScore() >= 0 || (l.getCreditType() != NO_SHOW && l.getCreditType() != LATE_QUIT)) throw new BizException("该记录无需申诉");
        if (l.getStatus() != S_VALID) throw new BizException("该记录已申诉或已处理");
        int days = cfg("gd.credit.appealDays", 7);
        if (l.getCreateTime() != null && l.getCreateTime().plusDays(days).isBefore(LocalDateTime.now())) throw new BizException("已超过 " + days + " 天申诉期");
        if (reason == null || reason.isBlank()) throw new BizException("请填写申诉理由");
        l.setStatus(S_APPEALING); l.setAppealReason(reason.length() > 250 ? reason.substring(0, 250) : reason); l.setAppealTime(LocalDateTime.now());
        logMapper.updateById(l);
    }

    /** 后台处理申诉 */
    @Transactional(rollbackFor = Exception.class)
    public void handle(Long logId, boolean pass, String remark, String handler) {
        GdCreditLog l = logMapper.selectById(logId);
        if (l == null) throw new BizException("记录不存在");
        if (l.getStatus() != S_APPEALING) throw new BizException("该记录不在申诉中");
        l.setStatus(pass ? S_APPROVED : S_REJECTED); l.setHandleBy(handler); l.setHandleTime(LocalDateTime.now()); l.setHandleRemark(remark);
        logMapper.updateById(l);
        String msg;
        if (pass) {
            GdCreditLog r = change(l.getMemberId(), l.getMatchId(), RESTORE, -l.getChangeScore(), "申诉通过，退回记录 #" + l.getId() + " 的扣分", null);
            if (l.getMatchId() != null && l.getCreditType() == NO_SHOW)
                mmMapper.update(null, new LambdaUpdateWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, l.getMatchId()).eq(GdMatchMember::getMemberId, l.getMemberId()).set(GdMatchMember::getAttend, 1));
            msg = "您的信用申诉已通过，已退回 " + (-l.getChangeScore()) + " 分，当前信用分 " + r.getAfterScore() + "。";
        } else msg = "您的信用申诉未通过" + (remark == null || remark.isBlank() ? "。" : "：" + remark);
        notifyService.send(l.getMemberId(), NotifyService.TYPE_SYSTEM, "信用申诉处理结果", msg, l.getId(), false);
    }

    /** 满员约局正常结束：未被标记爽约的参与者信用分 +N（满分不再记录） */
    @Transactional(rollbackFor = Exception.class)
    public int settleCompleted(List<GdMatch> ended) {
        int d = cfg("gd.credit.complete", 1), n = 0;
        if (d <= 0) return 0;
        for (GdMatch m : ended) {
            for (GdMatchMember mm : mmMapper.selectList(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, m.getId()).eq(GdMatchMember::getStatus, 0))) {
                if (Integer.valueOf(2).equals(mm.getAttend()) || score(mm.getMemberId()) >= FULL) continue;
                change(mm.getMemberId(), m.getId(), COMPLETE, d, "按时完成约局【" + m.getTitle() + "】", null);
                n++;
            }
        }
        return n;
    }
}
