package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * H5 移动端「一部手机办赛」裁判 / 组织者工作台 + 公开投屏扩展接口（签到墙/抽奖/开幕式资源）
 */
@RestController
@RequestMapping("/api/app")
@RequiredArgsConstructor
public class AppRefereeController {
    private final GdEventWorkerService workerService;
    private final GdEventService eventService;
    private final GdEventTableService tableService;
    private final GdBaseService baseService;
    private final GdOrgService orgService;
    private final GdMemberService memberService;
    private final GdEventResourceService resourceService;
    private final EventArrangeService arrangeService;
    private final EventProService proService;
    private final NameHelper nameHelper;

    @Data
    public static class MobileJudgeBody {
        private List<Map<String, Object>> deals;
        private Integer scoreA;
        private Integer scoreB;
        private String levelA;
        private String levelB;
        private Integer penaltyA;
        private Integer penaltyB;
        private BigDecimal adjPointA;
        private BigDecimal adjPointB;
        private Integer adjNetA;
        private Integer adjNetB;
        private Boolean lock;
        private String remark;
    }

    /** 校验当前会员对该赛事的执裁/办赛权限，并返回对应分桌记录（馆长/组织负责人拥有全桌权限） */
    private GdEventWorker assertAccess(Long eventId, Long uid) {
        GdEventWorker w = workerService.getOne(new LambdaQueryWrapper<GdEventWorker>()
                .eq(GdEventWorker::getEventId, eventId).eq(GdEventWorker::getMemberId, uid).last("limit 1"));
        if (w != null) return w;
        GdEvent e = arrangeService.event(eventId);
        boolean baseOwner = e.getBaseId() != null && baseService.count(new LambdaQueryWrapper<GdBase>()
                .eq(GdBase::getId, e.getBaseId()).eq(GdBase::getOwnerId, uid)) > 0;
        boolean orgOwner = e.getOrgId() != null && orgService.count(new LambdaQueryWrapper<GdOrg>()
                .eq(GdOrg::getId, e.getOrgId()).eq(GdOrg::getOwnerMemberId, uid)) > 0;
        if (!baseOwner && !orgOwner) throw new BizException(403, "您不是该赛事的裁判或组织者");
        GdEventWorker full = new GdEventWorker();
        full.setEventId(eventId); full.setMemberId(uid); full.setWorkType(1);
        full.setStartTable(1); full.setEndTable(999);
        GdMember m = memberService.getById(uid);
        full.setName(m != null ? m.getNickname() : "场馆负责人");
        return full;
    }

    /** 我执裁 / 管理的赛事列表 */
    @GetMapping("/referee/events")
    public R<List<Map<String, Object>>> myEvents() {
        Long uid = SecurityUtils.userId();
        List<GdEventWorker> ws = workerService.list(new LambdaQueryWrapper<GdEventWorker>()
                .eq(GdEventWorker::getMemberId, uid));
        Map<Long, GdEventWorker> wMap = ws.stream().collect(Collectors.toMap(GdEventWorker::getEventId, x -> x, (a, b) -> a));
        Set<Long> eids = new LinkedHashSet<>(wMap.keySet());

        List<Long> myBases = baseService.list(new LambdaQueryWrapper<GdBase>().eq(GdBase::getOwnerId, uid))
                .stream().map(GdBase::getId).toList();
        if (!myBases.isEmpty()) {
            eventService.list(new LambdaQueryWrapper<GdEvent>().in(GdEvent::getBaseId, myBases).ne(GdEvent::getStatus, 3))
                    .forEach(e -> eids.add(e.getId()));
        }
        List<Long> myOrgs = orgService.list(new LambdaQueryWrapper<GdOrg>().eq(GdOrg::getOwnerMemberId, uid))
                .stream().map(GdOrg::getId).toList();
        if (!myOrgs.isEmpty()) {
            eventService.list(new LambdaQueryWrapper<GdEvent>().in(GdEvent::getOrgId, myOrgs).ne(GdEvent::getStatus, 3))
                    .forEach(e -> eids.add(e.getId()));
        }
        if (eids.isEmpty()) return R.ok(List.of());
        List<GdEvent> evs = eventService.list(new LambdaQueryWrapper<GdEvent>()
                .in(GdEvent::getId, eids).ne(GdEvent::getStatus, 3)
                .orderByAsc(GdEvent::getStatus).orderByDesc(GdEvent::getStartTime));
        nameHelper.bases(evs, GdEvent::getBaseId, GdEvent::setBaseName);
        List<Map<String, Object>> out = new ArrayList<>();
        for (GdEvent e : evs) {
            GdEventWorker w = wMap.get(e.getId());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("event", e);
            String roleName = w == null ? "主办负责人" : switch (w.getWorkType() == null ? 2 : w.getWorkType()) {
                case 1 -> "裁判长";
                case 2 -> "执裁裁判";
                case 3 -> "编排员";
                case 4 -> "检录员";
                case 5 -> "志愿者";
                default -> "执裁裁判";
            };
            row.put("role", roleName);
            row.put("startTable", w == null ? 1 : w.getStartTable());
            row.put("endTable", w == null ? 99 : w.getEndTable());
            out.add(row);
        }
        return R.ok(out);
    }

    /** 手机裁判工作台单场看板 */
    @GetMapping("/referee/events/{eventId}/board")
    public R<Map<String, Object>> board(@PathVariable Long eventId, @RequestParam(required = false) Integer round) {
        GdEventWorker w = assertAccess(eventId, SecurityUtils.userId());
        GdEvent e = arrangeService.event(eventId);
        nameHelper.bases(new ArrayList<>(List.of(e)), GdEvent::getBaseId, GdEvent::setBaseName);
        int cur = e.getCurrentRound() == null ? 0 : e.getCurrentRound();
        int r = round == null || round < 1 || round > cur ? cur : round;
        List<GdEventTable> all = r == 0 ? List.of() : arrangeService.tables(eventId, r);
        arrangeService.fill(e, all, null);
        int st = w.getStartTable() == null ? 1 : w.getStartTable();
        int en = w.getEndTable() == null ? 999 : w.getEndTable();
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("event", e);
        res.put("worker", w);
        res.put("round", r);
        res.put("myRange", st + "~" + (en >= 99 ? "全部" : en) + " 桌");
        res.put("tables", all.stream().filter(t -> t.getTableNo() >= st && t.getTableNo() <= en).toList());
        res.put("allTablesCount", all.size());
        res.put("pending", all.stream().filter(t -> t.getStatus() != EventArrangeService.T_CONFIRMED && t.getStatus() != EventArrangeService.T_BYE).count());
        res.put("checkin", proService.checkinWall(eventId));
        res.put("standings", proService.proStandings(e));
        res.put("teamStandings", proService.teamStandings(e));
        return R.ok(res);
    }

    /** 手机端切换选手现场签到状态 */
    @PostMapping("/referee/events/{eventId}/checkin/{signupId}")
    public R<Void> toggleCheckin(@PathVariable Long eventId, @PathVariable Long signupId, @RequestParam(defaultValue = "true") boolean checkedIn) {
        assertAccess(eventId, SecurityUtils.userId());
        proService.batchCheckin(eventId, List.of(signupId), checkedIn);
        return R.okMsg(checkedIn ? "签到成功" : "已取消签到");
    }

    /** 手机端全员签到 */
    @PostMapping("/referee/events/{eventId}/checkin-all")
    public R<Integer> checkinAll(@PathVariable Long eventId) {
        assertAccess(eventId, SecurityUtils.userId());
        int n = proService.allCheckin(eventId, true);
        return R.ok("已完成全员签到（" + n + " 人/队）", n);
    }

    /** 手机端一键编排下一轮 */
    @PostMapping("/referee/events/{eventId}/next")
    public R<Integer> nextRound(@PathVariable Long eventId) {
        assertAccess(eventId, SecurityUtils.userId());
        int r = arrangeService.arrangeNext(eventId);
        return R.ok("第 " + r + " 轮编排完成", r);
    }

    /** 手机端查同单位对战冲突 */
    @GetMapping("/referee/events/{eventId}/conflicts")
    public R<List<Map<String, Object>>> conflicts(@PathVariable Long eventId, @RequestParam int round) {
        assertAccess(eventId, SecurityUtils.userId());
        return R.ok(proService.sameUnitConflicts(eventId, round));
    }

    /** 手机端单桌专业录分/判罚 */
    @PostMapping("/referee/tables/{tableId}/judge")
    public R<GdEventTable> judge(@PathVariable Long tableId, @RequestBody MobileJudgeBody b) {
        GdEventTable tb = tableService.getById(tableId);
        if (tb == null) throw new BizException("对阵桌不存在");
        GdEventWorker w = assertAccess(tb.getEventId(), SecurityUtils.userId());
        int st = w.getStartTable() == null ? 1 : w.getStartTable();
        int en = w.getEndTable() == null ? 999 : w.getEndTable();
        if (tb.getTableNo() < st || tb.getTableNo() > en) {
            throw new BizException(403, "您仅负责 " + st + "~" + en + " 号桌，无权操作第 " + tb.getTableNo() + " 桌");
        }
        String op = w.getName() != null ? w.getName() : SecurityUtils.username();
        return R.ok("成绩已确认", proService.proJudge(tableId, b.getDeals(), b.getScoreA(), b.getScoreB(),
                b.getLevelA(), b.getLevelB(), b.getPenaltyA(), b.getPenaltyB(),
                b.getAdjPointA(), b.getAdjPointB(), b.getAdjNetA(), b.getAdjNetB(),
                b.getLock(), b.getRemark(), op));
    }

    /** 手机端解锁单桌成绩 */
    @PostMapping("/referee/tables/{tableId}/unlock")
    public R<Void> unlock(@PathVariable Long tableId) {
        GdEventTable tb = tableService.getById(tableId);
        if (tb == null) throw new BizException("对阵桌不存在");
        assertAccess(tb.getEventId(), SecurityUtils.userId());
        proService.unlockTable(tableId);
        return R.okMsg("已解锁成绩，可重新录入");
    }

    /** 手机端现场抽奖 */
    @PostMapping("/referee/events/{eventId}/lottery/draw")
    public R<List<GdEventLotteryLog>> draw(@PathVariable Long eventId, @RequestParam Long itemId, @RequestParam(defaultValue = "1") int count) {
        assertAccess(eventId, SecurityUtils.userId());
        return R.ok("抽奖完成", proService.drawLottery(eventId, itemId, count));
    }

    // ==================== 公开大屏扩展接口（无需登录，仅返回脱敏数据） ====================
    @Anonymous
    @GetMapping("/events/{eventId}/checkin-wall")
    public R<Map<String, Object>> checkinWall(@PathVariable Long eventId) {
        return R.ok(proService.checkinWall(eventId));
    }

    @Anonymous
    @GetMapping("/events/{eventId}/lottery-screen")
    public R<Map<String, Object>> lotteryScreen(@PathVariable Long eventId) {
        return R.ok(proService.lotteryData(eventId));
    }

    @Anonymous
    @GetMapping("/events/{eventId}/pro-standings")
    public R<Map<String, Object>> proStandings(@PathVariable Long eventId) {
        GdEvent e = arrangeService.event(eventId);
        return R.ok(Map.of(
                "standings", proService.proStandings(e),
                "teamStandings", proService.teamStandings(e),
                "teamTopN", e.getTeamTopN() == null ? 2 : e.getTeamTopN(),
                "roundMinutes", e.getRoundMinutes() == null ? 50 : e.getRoundMinutes(),
                "dealsPerRound", e.getDealsPerRound() == null ? 9 : e.getDealsPerRound(),
                "screenConfig", e.getScreenConfig() == null ? "" : e.getScreenConfig()
        ));
    }

    @Anonymous
    @GetMapping("/event-resources")
    public R<List<GdEventResource>> resources() {
        return R.ok(resourceService.list(new LambdaQueryWrapper<GdEventResource>()
                .eq(GdEventResource::getStatus, 0).orderByAsc(GdEventResource::getSort, GdEventResource::getId)));
    }
}
