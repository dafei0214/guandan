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
    private final GdPromoRelationMapper relationMapper;
    private final GdPromoRewardMapper rewardMapper;
    private final PromoBizService promoBizService;

    @Override
    protected void fill(List<GdAgent> list) {
        if (list.isEmpty()) return;
        Set<Long> mids = list.stream().map(GdAgent::getMemberId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> pids = list.stream().map(GdAgent::getParentAgentId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, GdAgent> parents = pids.isEmpty() ? Map.of() : service.listByIds(pids).stream().collect(Collectors.toMap(GdAgent::getId, x -> x));
        parents.values().forEach(p -> mids.add(p.getMemberId()));
        Map<Long, GdMember> mm = mids.isEmpty() ? Map.of() : memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();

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
            long team = Integer.valueOf(1).equals(a.getLevel())
                    ? relationMapper.selectCount(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getAgentL1Id, a.getMemberId()))
                    : relationMapper.selectCount(new LambdaQueryWrapper<GdPromoRelation>().eq(GdPromoRelation::getAgentL2Id, a.getMemberId()));
            a.setTeamCount(team);
            long mb = rewardMapper.selectList(new LambdaQueryWrapper<GdPromoReward>()
                            .select(GdPromoReward::getBeans)
                            .eq(GdPromoReward::getBeneficiaryId, a.getMemberId())
                            .ne(GdPromoReward::getStatus, PromoBizService.RW_REVERSED)
                            .ge(GdPromoReward::getCreateTime, monthStart))
                    .stream().mapToLong(r -> r.getBeans() == null ? 0 : r.getBeans()).sum();
            a.setMonthBeans(mb);
            if (Integer.valueOf(1).equals(a.getLevel())) {
                a.setL2Count(service.count(new LambdaQueryWrapper<GdAgent>().eq(GdAgent::getParentAgentId, a.getId()).eq(GdAgent::getStatus, 0)));
            }
        }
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
        fill(list);
        return R.ok(list.stream().map(a -> Map.<String, Object>of(
                "value", a.getId(),
                "label", a.getCity() + " - " + (a.getMemberName() == null ? ("#" + a.getMemberId()) : a.getMemberName())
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
