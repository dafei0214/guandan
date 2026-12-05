package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 日常记分：按掼蛋升级规则记录每局结果（只记级数与胜负，不涉及任何金额）。
 * 规则：头游所在方升级，双上 +3、头游+三游 +2、头游+末游 +1，最高到 A；
 * 本局打的级 = 上一局获胜方的级（首局打 2）；打自己的 A 时须双上或头游+三游才算过 A，过 A 即本场结束；
 * 打 A 失败累计达到 gd.score.aFailLimit 次退回打 2（0 不退回）。
 */
@Service
@RequiredArgsConstructor
public class ScoreService {
    private final GdScoreGameMapper gameMapper;
    private final GdScoreRoundMapper roundMapper;
    private final ConfigService configService;

    public static String levelName(Integer l) {
        if (l == null) return "-";
        return switch (l) { case 11 -> "J"; case 12 -> "Q"; case 13 -> "K"; case 14 -> "A"; default -> String.valueOf(l); };
    }

    public GdScoreGame game(Long id, Long memberId) {
        GdScoreGame g = gameMapper.selectById(id);
        if (g == null || (memberId != null && !g.getMemberId().equals(memberId))) throw new BizException("记分不存在");
        return g;
    }

    public GdScoreGame create(Long memberId, GdScoreGame in) {
        GdScoreGame g = new GdScoreGame();
        g.setMemberId(memberId);
        g.setTeamA(blank(in.getTeamA()) ? "A队" : in.getTeamA().trim());
        g.setTeamB(blank(in.getTeamB()) ? "B队" : in.getTeamB().trim());
        g.setTitle(blank(in.getTitle()) ? g.getTeamA() + " vs " + g.getTeamB() : in.getTitle().trim());
        g.setPlayers(in.getPlayers()); g.setMatchId(in.getMatchId());
        g.setLevelA(2); g.setLevelB(2); g.setPlayLevel(2); g.setRoundCount(0); g.setStatus(0);
        gameMapper.insert(g);
        return g;
    }

    public Map<String, Object> detail(Long id, Long memberId) {
        GdScoreGame g = game(id, memberId);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("game", g);
        r.put("rounds", roundMapper.selectList(new LambdaQueryWrapper<GdScoreRound>().eq(GdScoreRound::getGameId, id).orderByAsc(GdScoreRound::getRoundNo)));
        r.put("aFailLimit", configService.getLong("gd.score.aFailLimit", 3));
        return r;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> addRound(Long id, Long memberId, String side, Integer result) {
        GdScoreGame g = game(id, memberId);
        if (g.getStatus() == 1) throw new BizException("本场已结束，可以撤销最后一局后继续");
        if (!"A".equals(side) && !"B".equals(side)) throw new BizException("请选择头游所在的一方");
        if (result == null || result < 1 || result > 3) throw new BizException("请选择本局结果");
        GdScoreRound r = new GdScoreRound();
        r.setGameId(id); r.setRoundNo(g.getRoundCount() + 1); r.setWinSide(side); r.setResult(result);
        roundMapper.insert(r);
        recompute(id);
        return detail(id, memberId);
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> undo(Long id, Long memberId) {
        game(id, memberId);
        GdScoreRound last = roundMapper.selectOne(new LambdaQueryWrapper<GdScoreRound>().eq(GdScoreRound::getGameId, id).orderByDesc(GdScoreRound::getRoundNo).last("limit 1"));
        if (last == null) throw new BizException("还没有记录");
        roundMapper.deleteById(last.getId());
        recompute(id);
        return detail(id, memberId);
    }

    @Transactional(rollbackFor = Exception.class)
    public void remove(Long id, Long memberId) {
        game(id, memberId);
        roundMapper.delete(new LambdaQueryWrapper<GdScoreRound>().eq(GdScoreRound::getGameId, id));
        gameMapper.deleteById(id);
    }

    /** 按局重放，计算每局后的级数与本场状态 */
    public void recompute(Long id) {
        int limit = (int) configService.getLong("gd.score.aFailLimit", 3);
        List<GdScoreRound> rs = roundMapper.selectList(new LambdaQueryWrapper<GdScoreRound>().eq(GdScoreRound::getGameId, id).orderByAsc(GdScoreRound::getRoundNo));
        Map<String, Integer> lv = new HashMap<>(Map.of("A", 2, "B", 2)), fails = new HashMap<>(Map.of("A", 0, "B", 0));
        int play = 2; String last = null, winner = null; int n = 0;
        for (GdScoreRound r : rs) {
            if (winner != null) { roundMapper.deleteById(r.getId()); continue; }
            String side = r.getWinSide(), lose = "A".equals(side) ? "B" : "A", note = null;
            int playThis = play;
            if (lv.get(side) == 14 && side.equals(last)) {
                if (r.getResult() <= 2) { winner = side; note = "过A，本场结束"; }
                else {
                    fails.merge(side, 1, Integer::sum); note = "打A未过（第" + fails.get(side) + "次）";
                    if (limit > 0 && fails.get(side) >= limit) { lv.put(side, 2); fails.put(side, 0); note += "，退回打2"; }
                }
            } else {
                if (lv.get(lose) == 14 && lose.equals(last)) {
                    fails.merge(lose, 1, Integer::sum); note = "对方打A未过（第" + fails.get(lose) + "次）";
                    if (limit > 0 && fails.get(lose) >= limit) { lv.put(lose, 2); fails.put(lose, 0); note += "，退回打2"; }
                }
                lv.put(side, Math.min(14, lv.get(side) + (4 - r.getResult())));
            }
            last = side; play = lv.get(side); n++;
            r.setPlayLevel(playThis); r.setLevelA(lv.get("A")); r.setLevelB(lv.get("B")); r.setNote(note);
            roundMapper.updateById(r);
        }
        GdScoreGame u = new GdScoreGame();
        u.setId(id); u.setLevelA(lv.get("A")); u.setLevelB(lv.get("B")); u.setPlayLevel(play); u.setRoundCount(n);
        u.setStatus(winner == null ? 0 : 1);
        gameMapper.updateById(u);
        gameMapper.update(null, new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<GdScoreGame>().eq(GdScoreGame::getId, id).set(GdScoreGame::getWinner, winner));
    }

    public List<GdScoreGame> my(Long memberId) {
        return gameMapper.selectList(new LambdaQueryWrapper<GdScoreGame>().eq(GdScoreGame::getMemberId, memberId).orderByDesc(GdScoreGame::getId).last("limit 50"));
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }
}
