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

import java.util.*;

/** 赛事编排与现场计分（裁判台） */
@RestController
@RequestMapping("/api/admin/gd/eventArrange")
@RequiredArgsConstructor
public class EventArrangeController {
    private final EventArrangeService arrangeService;
    private final GdEventService eventService;
    private final NameHelper nameHelper;

    @Data
    public static class JudgeBody { private List<Map<String, Object>> deals; private Integer scoreA; private Integer scoreB; private String remark; }

    @Data
    public static class SettingBody { private Integer playMode; private Integer format; private Integer totalRounds; }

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
        m.put("standings", arrangeService.standings(e));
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
        eventService.updateById(u);
        return R.okMsg("赛制已保存");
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
        return R.ok("成绩已确认", arrangeService.judge(id, b.getDeals(), b.getScoreA(), b.getScoreB(), b.getRemark(), SecurityUtils.get().getNickname()));
    }

    @PostMapping("/{eventId}/finish")
    @Perm("gd:eventArrange:finish")
    @Log(title = "赛事编排·结束并发放积分", type = Log.BizType.UPDATE)
    public R<Integer> finish(@PathVariable Long eventId) {
        int n = arrangeService.finish(eventId);
        return R.ok("赛事已结束，已为 " + n + " 位选手写入名次和积分", n);
    }
}
