package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;

/** 赛事编排与现场计分（裁判台） */
@RestController
@RequestMapping("/api/admin/gd/eventArrange")
@RequiredArgsConstructor
public class EventArrangeController {
    private final EventArrangeService arrangeService;
    private final EventProService proService;
    private final GdEventService eventService;
    private final GdEventWorkerService workerService;
    private final GdEventLotteryItemService lotteryItemService;
    private final GdEventLotteryLogService lotteryLogService;
    private final NameHelper nameHelper;

    @Data
    public static class JudgeBody {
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

    @Data
    public static class SettingBody {
        private Integer playMode;
        private Integer format;
        private Integer totalRounds;
        private Integer eventTag;
        private Integer dealsPerRound;
        private Integer roundMinutes;
        private Integer avoidSameUnit;
        private BigDecimal byePoints;
        private Integer byeCountWin;
        private Integer allowRematch;
        private String rankFactors;
        private Integer teamTopN;
        private String safetyNotice;
        private String contactName;
        private String contactPhone;
    }

    @Data
    public static class CheckinBody {
        private List<Long> signupIds;
        private Boolean checkedIn;
    }

    @Data
    public static class TempTableBody {
        private Integer roundNo;
        private String sideA;
        private String sideB;
        private String remark;
    }

    @GetMapping("/events")
    @Perm("gd:eventArrange:list")
    public R<List<GdEvent>> events() {
        List<GdEvent> l = eventService.list(new LambdaQueryWrapper<GdEvent>().ne(GdEvent::getStatus, 3).orderByAsc(GdEvent::getStatus).orderByDesc(GdEvent::getStartTime));
        nameHelper.bases(l, GdEvent::getBaseId, GdEvent::setBaseName);
        return R.ok(l);
    }

    @GetMapping("/{eventId}/board")
    @Perm("gd:eventArrange:list")
    public R<Map<String, Object>> board(@PathVariable Long eventId, @RequestParam(required = false) Integer round) {
        GdEvent e = arrangeService.event(eventId);
        nameHelper.bases(new ArrayList<>(List.of(e)), GdEvent::getBaseId, GdEvent::setBaseName);
        int cur = e.getCurrentRound() == null ? 0 : e.getCurrentRound();
        int r = round == null || round < 1 || round > cur ? cur : round;
        List<GdEventTable> tables = r == 0 ? new ArrayList<>() : arrangeService.tables(eventId, r);
        arrangeService.fill(e, tables, null);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("event", e);
        m.put("individual", arrangeService.individual(e));
        m.put("entryCount", arrangeService.entries(eventId).size());
        m.put("round", r);
        m.put("tables", tables);
        Map<Long, String> tableSigs = new LinkedHashMap<>();
        for (GdEventTable t : tables) tableSigs.put(t.getId(), arrangeService.signTable(eventId, t.getRoundNo(), t.getId()));
        m.put("tableSigs", tableSigs);
        m.put("standings", proService.proStandings(e));
        m.put("teamStandings", proService.teamStandings(e));
        m.put("checkin", proService.checkinWall(eventId));
        m.put("pending", tables.stream().filter(t -> t.getStatus() != EventArrangeService.T_CONFIRMED && t.getStatus() != EventArrangeService.T_BYE).count());
        return R.ok(m);
    }

    @PutMapping("/{eventId}/setting")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事编排·赛制设置", type = Log.BizType.UPDATE)
    public R<Void> setting(@PathVariable Long eventId, @RequestBody SettingBody b) {
        GdEvent e = arrangeService.event(eventId);
        boolean started = e.getCurrentRound() != null && e.getCurrentRound() > 0;
        if (started && b.getPlayMode() != null && !b.getPlayMode().equals(e.getPlayMode())) throw new BizException("已开始编排，不能修改参赛形式");
        if (b.getTotalRounds() != null && started && b.getTotalRounds() < e.getCurrentRound()) throw new BizException("总轮数不能少于已进行的轮数");
        GdEvent u = new GdEvent();
        u.setId(eventId); u.setPlayMode(b.getPlayMode()); u.setFormat(b.getFormat()); u.setTotalRounds(b.getTotalRounds());
        if (b.getEventTag() != null) u.setEventTag(b.getEventTag());
        if (b.getDealsPerRound() != null) u.setDealsPerRound(b.getDealsPerRound());
        if (b.getRoundMinutes() != null) u.setRoundMinutes(b.getRoundMinutes());
        if (b.getAvoidSameUnit() != null) u.setAvoidSameUnit(b.getAvoidSameUnit());
        if (b.getByePoints() != null) u.setByePoints(b.getByePoints());
        if (b.getByeCountWin() != null) u.setByeCountWin(b.getByeCountWin());
        if (b.getAllowRematch() != null) u.setAllowRematch(b.getAllowRematch());
        if (b.getRankFactors() != null && !b.getRankFactors().isBlank()) u.setRankFactors(b.getRankFactors());
        if (b.getTeamTopN() != null) u.setTeamTopN(b.getTeamTopN());
        if (b.getSafetyNotice() != null) u.setSafetyNotice(b.getSafetyNotice());
        if (b.getContactName() != null) u.setContactName(b.getContactName());
        if (b.getContactPhone() != null) u.setContactPhone(b.getContactPhone());
        eventService.updateById(u);
        return R.okMsg("比赛规则已保存");
    }

    @PostMapping("/{eventId}/next")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事编排·编排下一轮", type = Log.BizType.OTHER)
    public R<Integer> next(@PathVariable Long eventId) {
        int r = arrangeService.arrangeNext(eventId);
        return R.ok("第 " + r + " 轮编排完成，已通知选手就位", r);
    }

    @PostMapping("/{eventId}/undo")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事编排·撤销本轮", type = Log.BizType.DELETE)
    public R<Integer> undo(@PathVariable Long eventId) { return R.ok("已撤销本轮编排", arrangeService.undoRound(eventId)); }

    @PutMapping("/swap")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事编排·手动调桌", type = Log.BizType.UPDATE)
    public R<Void> swap(@RequestBody Map<String, Object> body) {
        Long a = body.get("tableIdA") == null ? null : Long.valueOf(String.valueOf(body.get("tableIdA")));
        Long b = body.get("tableIdB") == null ? null : Long.valueOf(String.valueOf(body.get("tableIdB")));
        String mode = body.get("mode") == null ? "tableNo" : String.valueOf(body.get("mode"));
        arrangeService.swapTables(a, b, mode, SecurityUtils.get().getNickname());
        return R.okMsg("sideB".equalsIgnoreCase(mode) ? "已交换两桌对手" : "已互换两桌桌号");
    }

    @PutMapping("/table/{id}")
    @Perm("gd:eventArrange:score")
    @Log(title = "赛事编排·裁判录分", type = Log.BizType.UPDATE)
    public R<GdEventTable> judge(@PathVariable Long id, @RequestBody JudgeBody b) {
        return R.ok("成绩已确认", proService.proJudge(id, b.getDeals(), b.getScoreA(), b.getScoreB(),
                b.getLevelA(), b.getLevelB(), b.getPenaltyA(), b.getPenaltyB(),
                b.getAdjPointA(), b.getAdjPointB(), b.getAdjNetA(), b.getAdjNetB(),
                b.getLock(), b.getRemark(), SecurityUtils.get().getNickname()));
    }

    @PostMapping("/table/{id}/unlock")
    @Perm("gd:eventArrange:score")
    @Log(title = "赛事编排·解锁单桌成绩", type = Log.BizType.UPDATE)
    public R<Void> unlockTable(@PathVariable Long id) {
        proService.unlockTable(id);
        return R.okMsg("已解锁该桌成绩");
    }

    @PostMapping("/{eventId}/lock")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事编排·桌次锁", type = Log.BizType.UPDATE)
    public R<Integer> lockRound(@PathVariable Long eventId, @RequestParam boolean lock) {
        return R.ok(lock ? "已锁定当前轮桌次" : "已解除桌次锁定", proService.toggleRoundLock(eventId, lock));
    }

    @GetMapping("/{eventId}/conflicts")
    @Perm("gd:eventArrange:list")
    public R<List<Map<String, Object>>> conflicts(@PathVariable Long eventId, @RequestParam int round) {
        return R.ok(proService.sameUnitConflicts(eventId, round));
    }

    @PostMapping("/{eventId}/table/add")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事编排·临时加桌", type = Log.BizType.INSERT)
    public R<GdEventTable> addTable(@PathVariable Long eventId, @RequestBody(required = false) TempTableBody b) {
        TempTableBody tb = b == null ? new TempTableBody() : b;
        return R.ok("已临时增加 1 桌", proService.addTempTable(eventId, tb.getRoundNo(), tb.getSideA(), tb.getSideB(), tb.getRemark()));
    }

    @DeleteMapping("/table/{tableId}")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事编排·删除桌次", type = Log.BizType.DELETE)
    public R<Void> delTable(@PathVariable Long tableId) {
        proService.deleteTempTable(tableId);
        return R.okMsg("已删除该桌次");
    }

    @PostMapping("/{eventId}/auto-pair")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事编排·单人自动配对", type = Log.BizType.UPDATE)
    public R<Integer> autoPair(@PathVariable Long eventId, @RequestParam(defaultValue = "random") String mode) {
        int n = proService.autoPairSingles(eventId, mode);
        return R.ok("已成功自动配对 " + n + " 支双人队伍", n);
    }

    // ==================== 检录签到与排重 ====================
    @GetMapping("/{eventId}/checkin")
    @Perm("gd:eventArrange:list")
    public R<Map<String, Object>> checkinList(@PathVariable Long eventId) {
        return R.ok(proService.checkinWall(eventId));
    }

    @PostMapping("/{eventId}/checkin/batch")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事检录·批量签到", type = Log.BizType.UPDATE)
    public R<Integer> batchCheckin(@PathVariable Long eventId, @RequestBody CheckinBody b) {
        boolean flag = !Boolean.FALSE.equals(b.getCheckedIn());
        int n = proService.batchCheckin(eventId, b.getSignupIds(), flag);
        return R.ok((flag ? "已签到 " : "已取消签到 ") + n + " 条", n);
    }

    @PostMapping("/{eventId}/checkin/all")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事检录·全员签到", type = Log.BizType.UPDATE)
    public R<Integer> allCheckin(@PathVariable Long eventId, @RequestParam(defaultValue = "true") boolean checkedIn) {
        int n = proService.allCheckin(eventId, checkedIn);
        return R.ok((checkedIn ? "已全员签到 " : "已取消全部签到 ") + n + " 条", n);
    }

    @GetMapping("/{eventId}/duplicates")
    @Perm("gd:eventArrange:list")
    public R<Map<String, Object>> duplicates(@PathVariable Long eventId) {
        return R.ok(proService.findDuplicates(eventId));
    }

    // ==================== 工作人员分桌指派 ====================
    @GetMapping("/{eventId}/workers")
    @Perm("gd:eventArrange:list")
    public R<List<GdEventWorker>> workers(@PathVariable Long eventId) {
        return R.ok(workerService.list(new LambdaQueryWrapper<GdEventWorker>()
                .eq(GdEventWorker::getEventId, eventId).orderByAsc(GdEventWorker::getSort, GdEventWorker::getId)));
    }

    @PostMapping("/{eventId}/workers")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事工作人员·保存", type = Log.BizType.INSERT)
    public R<GdEventWorker> saveWorker(@PathVariable Long eventId, @RequestBody GdEventWorker w) {
        if (w.getName() == null || w.getName().isBlank()) throw new BizException("请填写工作人员姓名");
        w.setEventId(eventId);
        if (w.getWorkType() == null) w.setWorkType(1);
        if (w.getStartTable() == null) w.setStartTable(1);
        if (w.getEndTable() == null) w.setEndTable(99);
        if (w.getId() == null) workerService.save(w); else workerService.updateById(w);
        return R.ok("已保存", w);
    }

    @DeleteMapping("/workers/{id}")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事工作人员·删除", type = Log.BizType.DELETE)
    public R<Void> delWorker(@PathVariable Long id) {
        workerService.removeById(id);
        return R.okMsg("已删除");
    }

    @PostMapping("/{eventId}/workers/pull")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事工作人员·拉取历史", type = Log.BizType.INSERT)
    public R<Integer> pullWorkers(@PathVariable Long eventId, @RequestParam Long fromEventId) {
        int n = proService.pullWorkers(eventId, fromEventId);
        return R.ok("已拉取 " + n + " 名工作人员", n);
    }

    // ==================== 投屏装修 & 现场抽奖 ====================
    @PutMapping("/{eventId}/screen-config")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事投屏·样式设置", type = Log.BizType.UPDATE)
    public R<Void> saveScreenConfig(@PathVariable Long eventId, @RequestBody Map<String, String> body) {
        GdEvent u = new GdEvent();
        u.setId(eventId);
        u.setScreenConfig(body.getOrDefault("screenConfig", "{}"));
        eventService.updateById(u);
        return R.okMsg("投屏配置已保存");
    }

    @GetMapping("/{eventId}/lottery")
    @Perm("gd:eventArrange:list")
    public R<Map<String, Object>> lottery(@PathVariable Long eventId) {
        return R.ok(proService.lotteryData(eventId));
    }

    @PostMapping("/{eventId}/lottery/items")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事抽奖·保存奖项", type = Log.BizType.INSERT)
    public R<GdEventLotteryItem> saveLotteryItem(@PathVariable Long eventId, @RequestBody GdEventLotteryItem it) {
        if (it.getTitle() == null || it.getTitle().isBlank() || it.getPrizeName() == null || it.getPrizeName().isBlank())
            throw new BizException("请填写奖项与奖品名称");
        it.setEventId(eventId);
        if (it.getTotalQty() == null || it.getTotalQty() < 1) it.setTotalQty(1);
        if (it.getPoolScope() == null) it.setPoolScope(1);
        if (it.getId() == null) { it.setDrawnQty(0); lotteryItemService.save(it); } else lotteryItemService.updateById(it);
        return R.ok("奖项已保存", it);
    }

    @DeleteMapping("/lottery/items/{id}")
    @Perm("gd:eventArrange:arrange")
    public R<Void> delLotteryItem(@PathVariable Long id) {
        lotteryItemService.removeById(id);
        return R.okMsg("已删除奖项");
    }

    @PostMapping("/{eventId}/lottery/draw")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事抽奖·执行抽取", type = Log.BizType.OTHER)
    public R<List<GdEventLotteryLog>> drawLottery(@PathVariable Long eventId, @RequestParam Long itemId, @RequestParam(defaultValue = "1") int count) {
        return R.ok("抽奖完成", proService.drawLottery(eventId, itemId, count));
    }

    @DeleteMapping("/{eventId}/lottery/logs")
    @Perm("gd:eventArrange:arrange")
    @Log(title = "赛事抽奖·重置记录", type = Log.BizType.DELETE)
    public R<Void> resetLottery(@PathVariable Long eventId) {
        lotteryLogService.remove(new LambdaQueryWrapper<GdEventLotteryLog>().eq(GdEventLotteryLog::getEventId, eventId));
        lotteryItemService.update(new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<GdEventLotteryItem>()
                .eq(GdEventLotteryItem::getEventId, eventId).set(GdEventLotteryItem::getDrawnQty, 0));
        return R.okMsg("已重置本场抽奖记录");
    }

    @PostMapping("/{eventId}/finish")
    @Perm("gd:eventArrange:finish")
    @Log(title = "赛事编排·结束并发放积分", type = Log.BizType.UPDATE)
    public R<Integer> finish(@PathVariable Long eventId) {
        int n = arrangeService.finish(eventId);
        return R.ok("赛事已结束，已为 " + n + " 位选手写入名次和积分", n);
    }
}
