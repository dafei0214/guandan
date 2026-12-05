package com.guandan.biz.app;

import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.R;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 赛事现场：实时榜单、对阵、扫码录分与对方确认 */
@RestController
@RequestMapping("/api/app")
@RequiredArgsConstructor
public class AppLiveController {
    private final EventArrangeService arrangeService;
    private final NameHelper nameHelper;

    @Data
    public static class SubmitBody { private List<Map<String, Object>> deals; }

    @Data
    public static class ConfirmBody { private Boolean agree; private String reason; }

    private Long me() {
        LoginUser u = SecurityUtils.get();
        return u != null && LoginUser.TYPE_APP.equals(u.getUserType()) ? u.getUserId() : null;
    }

    @Anonymous
    @GetMapping("/events/{id}/live")
    public R<Map<String, Object>> live(@PathVariable Long id, @RequestParam(required = false) Integer round) {
        GdEvent e = arrangeService.event(id);
        nameHelper.bases(new ArrayList<>(List.of(e)), GdEvent::getBaseId, GdEvent::setBaseName);
        int cur = e.getCurrentRound() == null ? 0 : e.getCurrentRound();
        int r = round == null || round < 1 || round > cur ? cur : round;
        List<GdEventTable> tables = r == 0 ? new ArrayList<>() : arrangeService.tables(id, r);
        Long uid = me();
        arrangeService.fill(e, tables, uid);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("event", e);
        m.put("individual", arrangeService.individual(e));
        m.put("round", r);
        m.put("tables", tables);
        m.put("standings", arrangeService.standings(e));
        m.put("myTable", tables.stream().filter(t -> t.getMySide() != null).findFirst().orElse(null));
        return R.ok(m);
    }

    @Anonymous
    @GetMapping("/events/{id}/screen")
    public R<Map<String, Object>> screen(@PathVariable Long id, @RequestParam(required = false) Integer round) {
        Map<String, Object> m = live(id, round).getData();
        @SuppressWarnings("unchecked")
        List<GdEventTable> tables = (List<GdEventTable>) m.get("tables");
        List<String> broadcasts = new ArrayList<>();
        for (GdEventTable t : tables) {
            if (t.getStatus() == EventArrangeService.T_CONFIRMED) {
                broadcasts.add(t.getTableNo() + " 号桌完赛：" + t.getNamesA() + " " + t.getScoreA() + " : " + t.getScoreB() + " " + t.getNamesB());
            } else if (t.getStatus() == EventArrangeService.T_SUBMITTED) {
                broadcasts.add(t.getTableNo() + " 号桌成绩待确认：" + t.getNamesA() + " " + t.getScoreA() + " : " + t.getScoreB() + " " + t.getNamesB());
            }
        }
        m.put("broadcasts", broadcasts);
        m.put("serverTime", java.time.LocalDateTime.now().toString().replace("T", " ").substring(0, 19));
        return R.ok(m);
    }

    @Anonymous
    @GetMapping("/event-table/{id}")
    public R<Map<String, Object>> table(@PathVariable Long id, @RequestParam(required = false) String sig) {
        List<GdEventTable> one = new ArrayList<>();
        Map<String, Object> m = new LinkedHashMap<>();
        GdEventTable tb = tableById(id);
        arrangeService.verifyTableSig(tb, sig);
        GdEvent e = arrangeService.event(tb.getEventId());
        one.add(tb);
        arrangeService.fill(e, one, me());
        m.put("event", Map.of("id", e.getId(), "name", e.getName(), "status", e.getStatus(), "currentRound", e.getCurrentRound() == null ? 0 : e.getCurrentRound()));
        m.put("table", tb);
        m.put("deals", arrangeService.parseDeals(tb.getDeals()));
        return R.ok(m);
    }

    private final GdEventTableService tableService;

    private GdEventTable tableById(Long id) {
        GdEventTable t = tableService.getById(id);
        if (t == null) throw new com.guandan.common.exception.BizException("对阵桌不存在，请重新扫描桌牌二维码");
        return t;
    }

    @PostMapping("/event-table/{id}/submit")
    public R<GdEventTable> submit(@PathVariable Long id, @RequestBody SubmitBody b) {
        GdEventTable t = arrangeService.submit(id, SecurityUtils.userId(), b.getDeals());
        return R.ok("已提交 " + t.getScoreA() + ":" + t.getScoreB() + "，等待对方确认", t);
    }

    @PostMapping("/event-table/{id}/confirm")
    public R<GdEventTable> confirm(@PathVariable Long id, @RequestBody ConfirmBody b) {
        boolean agree = !Boolean.FALSE.equals(b.getAgree());
        return R.ok(agree ? "成绩已确认，榜单已更新" : "已提出异议，请与对方重新录分或联系裁判", arrangeService.confirm(id, SecurityUtils.userId(), agree, b.getReason()));
    }
}
