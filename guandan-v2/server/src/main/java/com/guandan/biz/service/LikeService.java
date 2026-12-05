package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** 集赞解锁：发起 → 分享 → 牌友点赞 → 集满自动发券 */
@Service
@RequiredArgsConstructor
public class LikeService {
    public static final int L_OPEN = 0, L_UNLOCKED = 1, L_EXPIRED = 2;
    private final GdLikeTaskMapper taskMapper;
    private final GdLikeRecordMapper recordMapper;
    private final GdActivityMapper activityMapper;
    private final GdMemberMapper memberMapper;
    private final GroupBuyService groupBuyService;
    private final CouponBizService couponBizService;
    private final NotifyService notifyService;
    private final ConfigService configService;

    public GdLikeTask task(Long id) {
        GdLikeTask t = taskMapper.selectById(id);
        if (t == null) throw new BizException("集赞不存在");
        return t;
    }

    /** 发起集赞；已有进行中的任务时直接返回它 */
    @Transactional(rollbackFor = Exception.class)
    public GdLikeTask start(Long activityId, Long memberId) {
        GdActivity a = groupBuyService.activity(activityId);
        if (a.getActivityType() != GroupBuyService.T_ACTIVITY_LIKE) throw new BizException("该活动不是集赞活动");
        int ph = groupBuyService.phase(a);
        if (ph == 0) throw new BizException("活动尚未开始");
        if (ph == 2) throw new BizException("活动已结束");
        GdLikeTask open = taskMapper.selectOne(new LambdaQueryWrapper<GdLikeTask>().eq(GdLikeTask::getActivityId, activityId)
                .eq(GdLikeTask::getMemberId, memberId).eq(GdLikeTask::getStatus, L_OPEN).last("limit 1"));
        if (open != null) return open;
        int limit = a.getPerLimit() == null ? 1 : a.getPerLimit();
        long n = taskMapper.selectCount(new LambdaQueryWrapper<GdLikeTask>().eq(GdLikeTask::getActivityId, activityId).eq(GdLikeTask::getMemberId, memberId));
        if (n >= limit) throw new BizException("每人限发起 " + limit + " 次，您已参加过");
        GdLikeTask t = new GdLikeTask();
        t.setActivityId(activityId); t.setMemberId(memberId); t.setTarget(a.getLikeTarget() == null ? 10 : a.getLikeTarget());
        t.setLikedCount(0); t.setStatus(L_OPEN); t.setExpireTime(a.getEndTime()); t.setShareCode(newCode());
        taskMapper.insert(t);
        activityMapper.update(null, new LambdaUpdateWrapper<GdActivity>().eq(GdActivity::getId, activityId).setSql("joined_count = IFNULL(joined_count,0) + 1"));
        return t;
    }

    /** 8 位助力码（LK + 6 位数字），可口头或微信群转发，好友输入即可点赞 */
    private String newCode() {
        Random r = new Random();
        for (int i = 0; i < 10; i++) {
            String c = "LK" + String.format("%06d", r.nextInt(1_000_000));
            if (taskMapper.selectCount(new LambdaQueryWrapper<GdLikeTask>().eq(GdLikeTask::getShareCode, c)) == 0) return c;
        }
        throw new BizException("系统繁忙，请重试");
    }

    public GdLikeTask byCode(String code) {
        if (code == null || code.isBlank()) throw new BizException("请输入助力码");
        GdLikeTask t = taskMapper.selectOne(new LambdaQueryWrapper<GdLikeTask>().eq(GdLikeTask::getShareCode, code.trim().toUpperCase()));
        if (t == null) throw new BizException("助力码不存在，请核对");
        return t;
    }

    /**
     * 演示助力：发起人自己点“模拟牌友助力”，随机挑一位还没点过赞的演示会员代为点赞。
     * 仅在参数 gd.like.simulate=true（演示环境）时可用，正式环境关闭。
     */
    @Transactional(rollbackFor = Exception.class)
    public GdLikeTask simulate(Long taskId, Long ownerId) {
        if (!configService.getBool("gd.like.simulate", false)) throw new BizException("模拟助力仅在演示环境开放");
        GdLikeTask t = task(taskId);
        if (!t.getMemberId().equals(ownerId)) throw new BizException(403, "只能为自己的集赞模拟助力");
        Set<Long> done = recordMapper.selectList(new LambdaQueryWrapper<GdLikeRecord>().eq(GdLikeRecord::getTaskId, taskId)).stream().map(GdLikeRecord::getMemberId).collect(Collectors.toSet());
        done.add(ownerId);
        List<GdMember> cands = memberMapper.selectList(new LambdaQueryWrapper<GdMember>().eq(GdMember::getStatus, 0).notIn(GdMember::getId, done).last("limit 50"));
        if (cands.isEmpty()) throw new BizException("没有可模拟的演示牌友了");
        return like(taskId, cands.get(new Random().nextInt(cands.size())).getId(), true);
    }

    /** 给牌友点赞 */
    @Transactional(rollbackFor = Exception.class)
    public GdLikeTask like(Long taskId, Long memberId) { return like(taskId, memberId, false); }

    private GdLikeTask like(Long taskId, Long memberId, boolean simulated) {
        GdLikeTask t = task(taskId);
        if (t.getMemberId().equals(memberId)) throw new BizException("不能给自己点赞，分享给牌友吧");
        if (t.getStatus() == L_UNLOCKED) throw new BizException("TA 已经集满啦");
        if (t.getStatus() != L_OPEN || t.getExpireTime().isBefore(LocalDateTime.now())) throw new BizException("该集赞已结束");
        long today = recordMapper.selectCount(new LambdaQueryWrapper<GdLikeRecord>().eq(GdLikeRecord::getMemberId, memberId)
                .ge(GdLikeRecord::getCreateTime, LocalDate.now().atStartOfDay()));
        long limit = configService.getLong("gd.like.dailyLimit", 20);
        if (!simulated && today >= limit) throw new BizException("今天已点赞 " + limit + " 次，明天再来吧");
        GdLikeRecord r = new GdLikeRecord(); r.setTaskId(taskId); r.setMemberId(memberId);
        try { recordMapper.insert(r); } catch (DuplicateKeyException e) { throw new BizException("你已经为 TA 点过赞了"); }
        int n = taskMapper.update(null, new LambdaUpdateWrapper<GdLikeTask>().eq(GdLikeTask::getId, taskId).eq(GdLikeTask::getStatus, L_OPEN)
                .apply("liked_count < target").setSql("liked_count = liked_count + 1"));
        if (n == 0) throw new BizException("TA 已经集满啦");
        GdLikeTask after = task(taskId);
        GdActivity a = activityMapper.selectById(t.getActivityId());
        String an = a == null ? "集赞" : a.getName();
        GdMember liker = memberMapper.selectById(memberId);
        if (after.getLikedCount() >= after.getTarget()) {
            GdMemberCoupon c = couponBizService.issue(a.getCouponTemplateId(), t.getMemberId(), CouponBizService.SOURCE_LIKE);
            taskMapper.update(null, new LambdaUpdateWrapper<GdLikeTask>().eq(GdLikeTask::getId, taskId)
                    .set(GdLikeTask::getStatus, L_UNLOCKED).set(GdLikeTask::getUnlockTime, LocalDateTime.now()).set(GdLikeTask::getCouponId, c.getId()));
            notifyService.send(t.getMemberId(), NotifyService.TYPE_ACTIVITY, "集赞成功", "【" + an + "】已集满 " + after.getTarget() + " 个赞，" + c.getCouponName() + "已放入“我的优惠券”", taskId, true);
            after = task(taskId);
        } else {
            notifyService.send(t.getMemberId(), NotifyService.TYPE_ACTIVITY, "牌友为你点赞", (liker == null ? "有牌友" : liker.getNickname()) + " 为你的集赞【" + an + "】点了赞，还差 "
                    + (after.getTarget() - after.getLikedCount()) + " 个", taskId, false);
        }
        return after;
    }

    public void fill(List<GdLikeTask> l, boolean withLikers) {
        if (l.isEmpty()) return;
        Set<Long> mids = l.stream().map(GdLikeTask::getMemberId).collect(Collectors.toSet());
        Map<Long, List<GdLikeRecord>> recs = new HashMap<>();
        if (withLikers) {
            List<GdLikeRecord> all = recordMapper.selectList(new LambdaQueryWrapper<GdLikeRecord>()
                    .in(GdLikeRecord::getTaskId, l.stream().map(GdLikeTask::getId).toList()).orderByDesc(GdLikeRecord::getId));
            all.forEach(x -> { recs.computeIfAbsent(x.getTaskId(), k -> new ArrayList<>()).add(x); mids.add(x.getMemberId()); });
        }
        Map<Long, GdMember> mem = memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        Map<Long, String> act = new HashMap<>();
        for (GdLikeTask t : l) {
            GdMember m = mem.get(t.getMemberId());
            t.setMemberName(m == null ? "-" : m.getNickname());
            t.setActivityName(act.computeIfAbsent(t.getActivityId(), k -> { GdActivity a = activityMapper.selectById(k); return a == null ? "-" : a.getName(); }));
            if (withLikers) {
                List<Map<String, Object>> ls = new ArrayList<>();
                for (GdLikeRecord x : recs.getOrDefault(t.getId(), List.of())) {
                    GdMember lm = mem.get(x.getMemberId());
                    Map<String, Object> o = new LinkedHashMap<>();
                    o.put("memberId", x.getMemberId()); o.put("nickname", lm == null ? "-" : lm.getNickname());
                    o.put("rankLevel", lm == null ? null : lm.getRankLevel()); o.put("time", x.getCreateTime());
                    ls.add(o);
                }
                t.setLikers(ls);
            }
        }
    }

    public Map<String, Object> detail(Long taskId, Long viewer) {
        GdLikeTask t = task(taskId);
        fill(new ArrayList<>(List.of(t)), true);
        GdActivity a = activityMapper.selectById(t.getActivityId());
        groupBuyService.fill(new ArrayList<>(List.of(a)), null);
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("task", t); r.put("activity", a);
        r.put("mine", viewer != null && viewer.equals(t.getMemberId()));
        r.put("simulate", configService.getBool("gd.like.simulate", false));
        r.put("liked", viewer != null && t.getLikers().stream().anyMatch(x -> viewer.equals(x.get("memberId"))));
        return r;
    }

    public List<GdLikeTask> my(Long memberId) {
        List<GdLikeTask> l = taskMapper.selectList(new LambdaQueryWrapper<GdLikeTask>().eq(GdLikeTask::getMemberId, memberId).orderByDesc(GdLikeTask::getId));
        fill(l, false);
        return l;
    }

    /** 活动结束仍未集满的置为已过期 */
    public int expire() {
        return taskMapper.update(null, new LambdaUpdateWrapper<GdLikeTask>().eq(GdLikeTask::getStatus, L_OPEN)
                .lt(GdLikeTask::getExpireTime, LocalDateTime.now()).set(GdLikeTask::getStatus, L_EXPIRED));
    }
}
