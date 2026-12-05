package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.system.entity.SysServiceMonitor;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.system.entity.SysErrorLog;
import com.guandan.system.service.SysErrorLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/** 工作台统计 & 营销裂变数据 */
@RestController
@RequestMapping("/api/admin/gd")
@RequiredArgsConstructor
public class DashboardController {
    private final com.guandan.biz.service.GroupBuyService groupBuyService;
    private final GdMemberService memberService;
    private final GdBaseService baseService;
    private final GdBaseApplyService applyService;
    private final GdMatchService matchService;
    private final GdEventService eventService;
    private final GdCardOrderService orderService;
    private final GdVerifyRecordService verifyService;
    private final GdInviteRecordService inviteService;
    private final GdMemberCouponService couponService;
    private final SysErrorLogService errorLogService;
    private final NameHelper nameHelper;
    private final JdbcTemplate jdbc;
    private final com.guandan.job.ServiceGuard serviceGuard;

    @GetMapping("/dashboard")
    @Perm("gd:dashboard:view")
    public R<Map<String, Object>> dashboard() {
        LocalDate today = LocalDate.now();
        Map<String, Object> r = new LinkedHashMap<>();
        Map<String, Object> card = new LinkedHashMap<>();
        card.put("memberTotal", memberService.count());
        card.put("memberToday", memberService.count(new QueryWrapper<GdMember>().ge("create_time", today.atStartOfDay())));
        card.put("baseTotal", baseService.count(new QueryWrapper<GdBase>().eq("status", 0)));
        card.put("applyPending", applyService.count(new QueryWrapper<GdBaseApply>().eq("status", 0)));
        card.put("matchRecruiting", matchService.count(new QueryWrapper<GdMatch>().eq("status", 0)));
        card.put("matchToday", matchService.count(new QueryWrapper<GdMatch>().ge("create_time", today.atStartOfDay())));
        card.put("eventOpen", eventService.count(new QueryWrapper<GdEvent>().in("status", 0, 1)));
        card.put("verifyToday", verifyService.count(new QueryWrapper<GdVerifyRecord>().ne("status", 1).ge("create_time", today.atStartOfDay())));
        Map<String, Object> sale = jdbc.queryForMap("select count(*) cnt, ifnull(sum(amount),0) amt from gd_card_order where pay_status=1 and pay_time >= ?",
                today.withDayOfMonth(1).atStartOfDay());
        card.put("cardMonthCount", sale.get("cnt"));
        card.put("cardMonthAmount", sale.get("amt"));
        card.put("errorUnhandled", errorLogService.count(new QueryWrapper<SysErrorLog>().eq("handled", 0)));
        r.put("cards", card);

        List<String> days = new ArrayList<>();
        List<Long> members = new ArrayList<>(), matches = new ArrayList<>(), verifies = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            days.add(d.toString().substring(5));
            members.add(memberService.count(new QueryWrapper<GdMember>().ge("create_time", d.atStartOfDay()).lt("create_time", d.plusDays(1).atStartOfDay())));
            matches.add(matchService.count(new QueryWrapper<GdMatch>().ge("create_time", d.atStartOfDay()).lt("create_time", d.plusDays(1).atStartOfDay())));
            verifies.add(verifyService.count(new QueryWrapper<GdVerifyRecord>().ne("status", 1).ge("create_time", d.atStartOfDay()).lt("create_time", d.plusDays(1).atStartOfDay())));
        }
        r.put("trend", Map.of("days", days, "members", members, "matches", matches, "verifies", verifies));
        r.put("rankDist", jdbc.queryForList("select ifnull(d.dict_label, m.rank_level) name, count(*) value from gd_member m " +
                "left join sys_dict_data d on d.dict_type='gd_rank_level' and d.dict_value = m.rank_level group by m.rank_level, d.dict_label order by m.rank_level"));
        r.put("cardDist", jdbc.queryForList("select card_name name, count(*) value from gd_card_order where pay_status=1 group by card_name"));
        List<GdBaseApply> todo = applyService.list(new QueryWrapper<GdBaseApply>().eq("status", 0).orderByDesc("create_time").last("limit 5"));
        nameHelper.members(todo, GdBaseApply::getMemberId, GdBaseApply::setMemberName);
        r.put("todoApplies", todo);
        List<GdMatch> latest = matchService.list(new QueryWrapper<GdMatch>().orderByDesc("create_time").last("limit 6"));
        nameHelper.bases(latest, GdMatch::getBaseId, GdMatch::setBaseName);
        nameHelper.members(latest, GdMatch::getCreatorId, GdMatch::setCreatorName);
        r.put("latestMatches", latest);
        r.put("topBases", jdbc.queryForList("select b.name, count(v.id) value from gd_verify_record v join gd_base b on b.id=v.base_id " +
                "where v.status = 0 and v.create_time >= ? group by b.id, b.name order by value desc limit 5", today.minusDays(30).atStartOfDay()));
        // 服务运行与自动恢复守护概览
        List<SysServiceMonitor> services = serviceGuard.list();
        r.put("services", services.stream().map(x -> Map.of("name", x.getServiceName(), "status", x.getStatus(),
                "recoverCount", x.getRecoverCount() == null ? 0 : x.getRecoverCount(), "detail", x.getHealthDetail() == null ? "" : x.getHealthDetail())).toList());
        Map<String, Object> jobs = jdbc.queryForMap("select count(*) total, ifnull(sum(case when status=0 then 1 else 0 end),0) running from sys_job");
        jobs.put("failToday", jdbc.queryForObject("select count(*) from sys_job_log where status=1 and create_time >= ?", Long.class, today.atStartOfDay()));
        jobs.put("runToday", jdbc.queryForObject("select count(*) from sys_job_log where create_time >= ?", Long.class, today.atStartOfDay()));
        r.put("jobs", jobs);
        return R.ok(r);
    }

    /** 营销：裂变数据 */
    @GetMapping("/marketing/stats")
    @Perm("gd:inviteRecord:list")
    public R<Map<String, Object>> marketing(@RequestParam(defaultValue = "30") int days) {
        int safeDays = Math.min(Math.max(days, 1), 365);
        LocalDate start = LocalDate.now().minusDays(safeDays - 1L);
        Map<String, Object> r = new LinkedHashMap<>();
        long inviteTotal = inviteService.count();
        long invitedMembers = memberService.count(new QueryWrapper<GdMember>().isNotNull("inviter_id"));
        long inviters = jdbc.queryForObject("select count(distinct inviter_id) from gd_invite_record", Long.class);
        long couponIssued = couponService.count(new QueryWrapper<GdMemberCoupon>().eq("source", 1));
        long couponUsed = couponService.count(new QueryWrapper<GdMemberCoupon>().eq("source", 1).eq("status", 1));
        long memberTotal = Math.max(memberService.count(), 1);
        r.put("summary", Map.of("inviteTotal", inviteTotal, "inviters", inviters, "invitedRate", Math.round(invitedMembers * 1000.0 / memberTotal) / 10.0,
                "couponIssued", couponIssued, "couponUsed", couponUsed,
                "couponUseRate", couponIssued == 0 ? 0 : Math.round(couponUsed * 1000.0 / couponIssued) / 10.0,
                "periodInvites", inviteService.count(new QueryWrapper<GdInviteRecord>().ge("create_time", start.atStartOfDay()))));
        Map<String, Long> byDay = new HashMap<>();
        for (Map<String, Object> row : jdbc.queryForList(
                "select date_format(create_time, '%Y-%m-%d') d, count(*) cnt from gd_invite_record where create_time >= ? group by date_format(create_time, '%Y-%m-%d')",
                start.atStartOfDay())) {
            byDay.put(String.valueOf(row.get("d")), ((Number) row.get("cnt")).longValue());
        }
        List<String> x = new ArrayList<>(safeDays);
        List<Long> y = new ArrayList<>(safeDays);
        for (int i = safeDays - 1; i >= 0; i--) {
            LocalDate d = LocalDate.now().minusDays(i);
            x.add(d.toString().substring(5));
            y.add(byDay.getOrDefault(d.toString(), 0L));
        }
        r.put("trend", Map.of("days", x, "counts", y));
        r.put("activity", groupBuyService.stats());
        List<Map<String, Object>> topInviters = jdbc.queryForList("select m.id, m.nickname, m.phone, count(i.id) cnt, max(i.create_time) lastTime from gd_invite_record i " +
                "join gd_member m on m.id=i.inviter_id group by m.id, m.nickname, m.phone order by cnt desc limit 10");
        for (Map<String, Object> row : topInviters) {
            Object ph = row.get("phone");
            if (ph != null) row.put("phone", PrivacyService.maskPhone(String.valueOf(ph)));
        }
        r.put("topInviters", topInviters);
        return R.ok(r);
    }
}
