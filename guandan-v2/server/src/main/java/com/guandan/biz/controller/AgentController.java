package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** 两级代理管理 */
@RestController
@RequestMapping("/api/admin/gd/agent")
@RequiredArgsConstructor
public class AgentController extends BaseCrudController<GdAgentService, GdAgent> {
    @Override public String permPrefix() { return "gd:agent"; }
    @Override public String moduleName() { return "代理管理"; }

    private final GdMemberMapper memberMapper;
    private final PromoBizService promoBizService;
    private final org.springframework.jdbc.core.JdbcTemplate jdbc;

    @Override
    protected void fill(List<GdAgent> list) {
        if (list.isEmpty()) return;
        Set<Long> agentMids = list.stream().map(GdAgent::getMemberId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> mids = new HashSet<>(agentMids);
        Set<Long> pids = list.stream().map(GdAgent::getParentAgentId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, GdAgent> parents = pids.isEmpty() ? Map.of() : service.listByIds(pids).stream().collect(Collectors.toMap(GdAgent::getId, x -> x));
        parents.values().forEach(p -> mids.add(p.getMemberId()));
        Map<Long, GdMember> mm = mids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();

        // 批量聚合替代 3N 次 N+1 查询
        Map<Long, Long> l1Team = batchCount("SELECT agent_l1_id k, COUNT(*) v FROM gd_promo_relation WHERE agent_l1_id IN (%s) GROUP BY agent_l1_id",
                list.stream().filter(a -> Integer.valueOf(1).equals(a.getLevel())).map(GdAgent::getMemberId).filter(Objects::nonNull).toList());
        Map<Long, Long> l2Team = batchCount("SELECT agent_l2_id k, COUNT(*) v FROM gd_promo_relation WHERE agent_l2_id IN (%s) GROUP BY agent_l2_id",
                list.stream().filter(a -> !Integer.valueOf(1).equals(a.getLevel())).map(GdAgent::getMemberId).filter(Objects::nonNull).toList());
        Map<Long, Long> l2Subs = batchCount("SELECT parent_agent_id k, COUNT(*) v FROM gd_agent WHERE status = 0 AND parent_agent_id IN (%s) GROUP BY parent_agent_id",
                list.stream().filter(a -> Integer.valueOf(1).equals(a.getLevel())).map(GdAgent::getId).filter(Objects::nonNull).toList());
        Map<Long, Long> monthBeansMap = new HashMap<>();
        if (!agentMids.isEmpty()) {
            String ph = agentMids.stream().map(x -> "?").collect(Collectors.joining(","));
            List<Object> args = new ArrayList<>();
            args.add(PromoBizService.RW_REVERSED);
            args.add(monthStart);
            args.addAll(agentMids);
            for (Map<String, Object> r : jdbc.queryForList(
                    "SELECT beneficiary_id k, IFNULL(SUM(beans),0) v FROM gd_promo_reward WHERE status <> ? AND create_time >= ? AND beneficiary_id IN (" + ph + ") GROUP BY beneficiary_id",
                    args.toArray())) {
                monthBeansMap.put(((Number) r.get("k")).longValue(), ((Number) r.get("v")).longValue());
            }
        }

        for (GdAgent a : list) {
            GdMember m = mm.get(a.getMemberId());
            if (m != null) {
                a.setMemberName(m.getNickname());
                a.setPhone(m.getPhone());
                a.setInviteCode(m.getInviteCode());
            }
            if (a.getParentAgentId() != null) {
                GdAgent p = parents.get(a.getParentAgentId());
                GdMember pm = p == null ? null : mm.get(p.getMemberId());
                a.setParentName(pm == null ? ("#" + a.getParentAgentId()) : (pm.getNickname() + "（" + p.getCity() + "）"));
            }
            boolean isL1 = Integer.valueOf(1).equals(a.getLevel());
            a.setTeamCount(isL1 ? l1Team.getOrDefault(a.getMemberId(), 0L) : l2Team.getOrDefault(a.getMemberId(), 0L));
            a.setMonthBeans(monthBeansMap.getOrDefault(a.getMemberId(), 0L));
            if (isL1) a.setL2Count(l2Subs.getOrDefault(a.getId(), 0L));
        }
    }

    private Map<Long, Long> batchCount(String sqlTpl, List<Long> ids) {
        Map<Long, Long> out = new HashMap<>();
        List<Long> uniq = ids.stream().distinct().toList();
        if (uniq.isEmpty()) return out;
        String ph = uniq.stream().map(x -> "?").collect(Collectors.joining(","));
        for (Map<String, Object> r : jdbc.queryForList(String.format(sqlTpl, ph), uniq.toArray())) {
            out.put(((Number) r.get("k")).longValue(), ((Number) r.get("v")).longValue());
        }
        return out;
    }

    @Override
    protected void beforeSave(GdAgent a, boolean isAdd) {
        if (a.getMemberId() == null) throw new BizException("请选择关联会员");
        if (a.getCity() == null || a.getCity().isBlank()) throw new BizException("请填写代理城市");
        if (a.getLevel() == null) a.setLevel(2);
        if (a.getStatus() == null) a.setStatus(0);
        if (isAdd && service.count(new LambdaQueryWrapper<GdAgent>().eq(GdAgent::getMemberId, a.getMemberId())) > 0) {
            throw new BizException("该会员已是代理，请直接编辑");
        }
        if (a.getLevel() == 1 && a.getStatus() == 0) {
            promoBizService.checkCityExclusive(a.getCity(), isAdd ? null : a.getId());
            a.setParentAgentId(null);
        }
        if (isAdd && a.getSignTime() == null) a.setSignTime(LocalDateTime.now());
    }

    @GetMapping("/l1-options")
    @Perm("gd:agent:list")
    public R<List<Map<String, Object>>> l1Options() {
        List<GdAgent> list = service.list(new LambdaQueryWrapper<GdAgent>().eq(GdAgent::getLevel, 1).eq(GdAgent::getStatus, 0).orderByAsc(GdAgent::getCity));
        Set<Long> mids = list.stream().map(GdAgent::getMemberId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> names = mids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(mids).stream()
                .collect(Collectors.toMap(GdMember::getId, GdMember::getNickname, (a, b) -> a));
        return R.ok(list.stream().map(a -> Map.<String, Object>of(
                "value", a.getId(),
                "label", a.getCity() + " - " + names.getOrDefault(a.getMemberId(), "#" + a.getMemberId())
        )).toList());
    }

    @PostMapping("/{id}/quit")
    @Perm("gd:agent:quit")
    @Log(title = "代理解约与会员转移", type = Log.BizType.UPDATE)
    public R<Integer> quit(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        String mode = body == null ? null : body.get("mode");
        String reason = body == null ? null : body.get("reason");
        int moved = promoBizService.quitAgent(id, mode, reason);
        return R.ok("已解约，已转移名下会员归属 " + moved + " 人", moved);
    }
}
