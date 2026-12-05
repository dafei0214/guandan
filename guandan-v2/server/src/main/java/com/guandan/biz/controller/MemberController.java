package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.GdMemberCardMapper;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.TokenService;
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
    private final TokenService tokenService;
    private final com.guandan.system.service.DictService dictService;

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
            if (m.getRegisterType() == null) m.setRegisterType(4);
            if (m.getPrivacyFlags() == null) m.setPrivacyFlags(PrivacyService.DEFAULT_FLAGS);
            m.setBalance(java.math.BigDecimal.ZERO);
            m.setBeans(0);
            m.setInviterId(null);
            m.setWxOpenid(null);
        } else {
            m.setPassword(null);
            m.setPoints(null);
            m.setInviteCode(null);
            m.setBalance(null);
            m.setBeans(null);
            m.setCreditScore(null);
            m.setInviterId(null);
            m.setWxOpenid(null);
            m.setRegisterType(null);
            m.setMatchCount(null);
            m.setRealAuthStatus(null);
            m.setIdCardMask(null);
            m.setBirthYear(null);
            m.setIsMinor(null);
            m.setRealAuthTime(null);
            m.setRealAuthRewarded(null);
            m.setSilverBalance(null);
            m.setVipPlanCode(null);
            m.setVipExpireTime(null);
            if (m.getRankLevel() != null) {
                memberBizService.changeRank(m.getId(), m.getRankLevel(), "后台编辑资料修改段位");
                m.setRankLevel(null);
            }
            if (Integer.valueOf(1).equals(m.getStatus())) {
                tokenService.removeByUser(LoginUser.TYPE_APP, m.getId());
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
        tokenService.removeByUser(LoginUser.TYPE_APP, b.getId());
        return R.okMsg("密码已重置，已强制目标会员重新登录");
    }

    /** 排行榜行（导出用） */
    @Data
    public static class RankingRow {
        @com.alibaba.excel.annotation.ExcelProperty("名次") private Integer no;
        @com.alibaba.excel.annotation.ExcelProperty("会员ID") private Long id;
        @com.alibaba.excel.annotation.ExcelProperty("昵称") private String nickname;
        @com.alibaba.excel.annotation.ExcelProperty("手机号") private String phone;
        @com.alibaba.excel.annotation.ExcelProperty("城市") private String city;
        @com.alibaba.excel.annotation.ExcelProperty("段位") private String rankName;
        @com.alibaba.excel.annotation.ExcelProperty("积分") private Integer points;
        @com.alibaba.excel.annotation.ExcelProperty("参赛次数") private Integer matchCount;
        @com.alibaba.excel.annotation.ExcelIgnore private Integer rankLevel;
    }

    private List<RankingRow> ranking(String type, int limit) {
        LambdaQueryWrapper<GdMember> qw = new LambdaQueryWrapper<GdMember>().eq(GdMember::getStatus, 0);
        if ("rank".equals(type)) qw.orderByDesc(GdMember::getRankLevel).orderByDesc(GdMember::getPoints);
        else qw.orderByDesc(GdMember::getPoints).orderByDesc(GdMember::getRankLevel);
        qw.orderByAsc(GdMember::getId).last("limit " + limit);
        Map<String, String> ranks = new HashMap<>();
        dictService.getByType("gd_rank_level").forEach(d -> ranks.put(d.getDictValue(), d.getDictLabel()));
        List<RankingRow> rows = new ArrayList<>();
        int i = 0;
        for (GdMember m : service.list(qw)) {
            RankingRow r = new RankingRow();
            r.setNo(++i); r.setId(m.getId()); r.setNickname(m.getNickname()); r.setPhone(m.getPhone()); r.setCity(m.getCity());
            r.setRankLevel(m.getRankLevel()); r.setRankName(ranks.getOrDefault(String.valueOf(m.getRankLevel()), String.valueOf(m.getRankLevel())));
            r.setPoints(m.getPoints()); r.setMatchCount(m.getMatchCount());
            rows.add(r);
        }
        return rows;
    }

    /** 排行榜预览：type=points 积分榜 / rank 段位榜（与 H5 一致，前 100 名） */
    @GetMapping("/ranking")
    @Perm("@:list")
    public R<List<RankingRow>> rankingList(@RequestParam(defaultValue = "points") String type) { return R.ok(ranking(type, 100)); }

    /** 导出排行榜（前 1000 名） */
    @GetMapping("/ranking/export")
    @Perm("@:export")
    @Log(title = "导出排行榜", type = Log.BizType.EXPORT, saveParam = false)
    public void rankingExport(@RequestParam(defaultValue = "points") String type, jakarta.servlet.http.HttpServletResponse resp) {
        com.guandan.common.excel.ExcelUtils.export(resp, "rank".equals(type) ? "段位排行榜" : "积分排行榜", RankingRow.class, ranking(type, 1000));
    }
}
