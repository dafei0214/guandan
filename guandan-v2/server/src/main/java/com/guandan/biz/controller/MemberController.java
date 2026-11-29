package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.GdMemberCardMapper;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.controller.AuthController;
import com.guandan.system.service.ConfigService;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/** 会员用户管理（含积分调整、段位修改） */
@RestController
@RequestMapping("/api/admin/gd/member")
@RequiredArgsConstructor
public class MemberController extends BaseCrudController<GdMemberService, GdMember> {
    private final MemberBizService memberBizService;
    private final GdMemberCardMapper cardMapper;
    private final ConfigService configService;

    @Override public String permPrefix() { return "gd:member"; }
    @Override public String moduleName() { return "会员用户"; }
    @Override protected Set<String> templateExclude() { return Set.of("inviteCode", "inviterId", "lastLoginTime", "points", "matchCount"); }

    @Data
    public static class PointBody { private Long memberId; private Integer delta; private Integer level; private String remark; }

    @Override
    protected void fill(List<GdMember> list) {
        if (list.isEmpty()) return;
        Set<Long> inviterIds = list.stream().map(GdMember::getInviterId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> names = inviterIds.isEmpty() ? Map.of() : service.listByIds(inviterIds).stream().collect(Collectors.toMap(GdMember::getId, GdMember::getNickname));
        Map<Long, Integer> remain = cardMapper.selectList(new LambdaQueryWrapper<GdMemberCard>()
                        .in(GdMemberCard::getMemberId, list.stream().map(GdMember::getId).toList()).eq(GdMemberCard::getStatus, 0)
                        .gt(GdMemberCard::getExpireTime, LocalDateTime.now()))
                .stream().collect(Collectors.groupingBy(GdMemberCard::getMemberId, Collectors.summingInt(GdMemberCard::getRemainTimes)));
        for (GdMember m : list) {
            m.setInviterName(names.get(m.getInviterId()));
            m.setCardRemainTimes(remain.getOrDefault(m.getId(), 0));
        }
    }

    @Override
    protected void beforeSave(GdMember m, boolean isAdd) {
        if (m.getPhone() != null && !m.getPhone().matches("^1\\d{10}$")) throw new BizException("手机号格式不正确");
        if (m.getPhone() != null && service.count(new LambdaQueryWrapper<GdMember>().eq(GdMember::getPhone, m.getPhone())
                .ne(m.getId() != null, GdMember::getId, m.getId())) > 0) throw new BizException("手机号 " + m.getPhone() + " 已注册");
        if (isAdd) {
            if (m.getPhone() == null) throw new BizException("手机号不能为空");
            String pwd = m.getPassword() == null || m.getPassword().isBlank() ? configService.get("sys.user.initPassword", "Gd123456") : m.getPassword();
            m.setPassword(AuthController.ENCODER.encode(pwd));
            m.setInviteCode(memberBizService.newInviteCode());
            if (m.getNickname() == null) m.setNickname("掼友" + m.getPhone().substring(7));
            if (m.getRankLevel() == null) m.setRankLevel(1);
            if (m.getPoints() == null) m.setPoints(0);
            if (m.getMatchCount() == null) m.setMatchCount(0);
            if (m.getStatus() == null) m.setStatus(0);
        } else {
            m.setPassword(null);
            m.setPoints(null);
            m.setInviteCode(null);
            if (m.getRankLevel() != null) {
                memberBizService.changeRank(m.getId(), m.getRankLevel(), "后台编辑资料修改段位");
                m.setRankLevel(null);
            }
        }
    }

    @PostMapping("/points")
    @Perm("@:points")
    @Log(title = "会员积分调整", type = Log.BizType.UPDATE)
    public R<Integer> points(@RequestBody PointBody b) {
        if (b.getDelta() == null || b.getDelta() == 0) throw new BizException("请输入调整积分");
        return R.ok(memberBizService.addPoints(b.getMemberId(), b.getDelta(), MemberBizService.POINT_ADJUST, null,
                b.getRemark() == null ? "后台调整" : b.getRemark()));
    }

    @PutMapping("/rank")
    @Perm("@:rank")
    @Log(title = "会员段位修改", type = Log.BizType.UPDATE)
    public R<Void> rank(@RequestBody PointBody b) {
        memberBizService.changeRank(b.getMemberId(), b.getLevel(), b.getRemark() == null ? "后台修改段位" : b.getRemark());
        return R.ok();
    }

    @PutMapping("/resetPwd")
    @Perm("@:edit")
    @Log(title = "会员用户", type = Log.BizType.UPDATE, saveParam = false)
    public R<Void> resetPwd(@RequestBody GdMember b) {
        String pwd = configService.get("sys.user.initPassword", "Gd123456");
        GdMember u = new GdMember();
        u.setId(b.getId());
        u.setPassword(AuthController.ENCODER.encode(pwd));
        service.updateById(u);
        return R.okMsg("密码已重置为：" + pwd);
    }
}
