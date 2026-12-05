package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/** 我的信用分：分值、规则、记录与申诉 */
@RestController
@RequestMapping("/api/app/credit")
@RequiredArgsConstructor
public class AppCreditController {
    private final CreditService creditService;
    private final GdCreditLogService logService;
    private final GdMatchService matchService;

    @Data
    public static class AppealBody { private String reason; }

    @GetMapping
    public R<Map<String, Object>> mine() {
        Long uid = SecurityUtils.userId();
        List<GdCreditLog> logs = logService.list(new LambdaQueryWrapper<GdCreditLog>().eq(GdCreditLog::getMemberId, uid).orderByDesc(GdCreditLog::getId).last("limit 50"));
        Set<Long> ids = new HashSet<>();
        logs.forEach(x -> { if (x.getMatchId() != null) ids.add(x.getMatchId()); });
        Map<Long, String> t = new HashMap<>();
        if (!ids.isEmpty()) matchService.listByIds(ids).forEach(m -> t.put(m.getId(), m.getTitle()));
        logs.forEach(x -> x.setMatchTitle(t.get(x.getMatchId())));
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("score", creditService.score(uid));
        r.put("rules", creditService.rules());
        r.put("logs", logs);
        return R.ok(r);
    }

    @PostMapping("/{id}/appeal")
    public R<Void> appeal(@PathVariable Long id, @RequestBody AppealBody b) {
        creditService.appeal(id, SecurityUtils.userId(), b.getReason());
        return R.okMsg("申诉已提交，平台将在 1-3 个工作日内处理");
    }
}
