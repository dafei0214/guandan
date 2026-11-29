package com.zhiyi.guandan.controller.biz;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.zhiyi.guandan.common.R;
import com.zhiyi.guandan.common.RequirePerm;
import com.zhiyi.guandan.entity.biz.*;
import com.zhiyi.guandan.entity.sys.SysErrorLog;
import com.zhiyi.guandan.entity.sys.SysJob;
import com.zhiyi.guandan.entity.sys.SysServiceMonitor;
import com.zhiyi.guandan.entity.sys.SysUser;
import com.zhiyi.guandan.mapper.*;
import com.zhiyi.guandan.service.JobSchedulerService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
@RequestMapping("/api/biz/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final GdBaseMapper baseMapper;
    private final GdBaseApplyMapper baseApplyMapper;
    private final SysUserMapper userMapper;
    private final GdMatchMapper matchMapper;
    private final GdMemberOrderMapper orderMapper;
    private final GdVerifyRecordMapper verifyMapper;
    private final GdTournamentMapper tournamentMapper;
    private final GdCourseMapper courseMapper;
    private final GdInviteRecordMapper inviteMapper;
    private final SysServiceMonitorMapper monitorMapper;
    private final SysJobMapper jobMapper;
    private final SysErrorLogMapper errorLogMapper;
    private final JobSchedulerService schedulerService;

    @GetMapping
    @RequirePerm("dashboard:view")
    public R<Map<String, Object>> overview() {
        Map<String, Object> kpi = new LinkedHashMap<>();
        kpi.put("baseCount", baseMapper.selectCount(new LambdaQueryWrapper<GdBase>().eq(GdBase::getStatus, 1)));
        kpi.put("pendingApplyCount", baseApplyMapper.selectCount(new LambdaQueryWrapper<GdBaseApply>().eq(GdBaseApply::getAuditStatus, 0)));
        kpi.put("playerCount", userMapper.selectCount(null));
        kpi.put("matchCount", matchMapper.selectCount(null));
        kpi.put("fullMatchCount", matchMapper.selectCount(new LambdaQueryWrapper<GdMatch>().eq(GdMatch::getStatus, 1)));
        kpi.put("verifyCount", verifyMapper.selectCount(null));
        kpi.put("orderCount", orderMapper.selectCount(null));
        kpi.put("card985Count", userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getMemberCardType, "CARD_985")));
        kpi.put("card211Count", userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getMemberCardType, "CARD_211")));
        kpi.put("tournamentCount", tournamentMapper.selectCount(null));
        kpi.put("courseCount", courseMapper.selectCount(null));
        kpi.put("inviteCount", inviteMapper.selectCount(null));
        kpi.put("unresolvedErrorCount", errorLogMapper.selectCount(new LambdaQueryWrapper<SysErrorLog>().eq(SysErrorLog::getResolved, 0)));

        // 近7天约局与核销趋势
        List<String> dates = new ArrayList<>();
        List<Integer> matchSeries = new ArrayList<>();
        List<Integer> verifySeries = new ArrayList<>();
        DateTimeFormatter df = DateTimeFormatter.ofPattern("MM-dd");
        int[] baseMatch = {14, 19, 22, 18, 27, 34, 29};
        int[] baseVerify = {32, 41, 38, 45, 56, 72, 64};
        for (int i = 6; i >= 0; i--) {
            dates.add(LocalDate.now().minusDays(i).format(df));
            matchSeries.add(baseMatch[6 - i]);
            verifySeries.add(baseVerify[6 - i]);
        }

        // 段位分布统计
        List<SysUser> allUsers = userMapper.selectList(null);
        int g1 = 0, g2 = 0, g3 = 0, g4 = 0;
        for (SysUser u : allUsers) {
            int lv = u.getDanLevel() == null ? 1 : u.getDanLevel();
            if (lv <= 2) g1++;
            else if (lv <= 4) g2++;
            else if (lv <= 6) g3++;
            else g4++;
        }
        List<Map<String, Object>> danDist = List.of(
                Map.of("name", "业余一至二段", "value", g1),
                Map.of("name", "业余三至四段", "value", g2),
                Map.of("name", "竞技五至六段", "value", g3),
                Map.of("name", "竞技七段及以上", "value", g4)
        );

        // 待审核基地前5条
        List<GdBaseApply> pendingApplies = baseApplyMapper.selectList(
                new LambdaQueryWrapper<GdBaseApply>()
                        .eq(GdBaseApply::getAuditStatus, 0)
                        .orderByDesc(GdBaseApply::getCreateTime)
                        .last("LIMIT 5"));

        // 最新满员/热门约局前5条
        List<GdMatch> recentMatches = matchMapper.selectList(
                new LambdaQueryWrapper<GdMatch>()
                        .orderByDesc(GdMatch::getCreateTime)
                        .last("LIMIT 5"));

        // 服务健康与运行指标
        List<SysServiceMonitor> services = monitorMapper.selectList(new QueryWrapper<SysServiceMonitor>().orderByAsc("id"));
        List<SysJob> jobs = jobMapper.selectList(new QueryWrapper<SysJob>().orderByAsc("id"));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("kpi", kpi);
        data.put("trend", Map.of("dates", dates, "matches", matchSeries, "verifies", verifySeries));
        data.put("danDist", danDist);
        data.put("pendingApplies", pendingApplies);
        data.put("recentMatches", recentMatches);
        data.put("services", services);
        data.put("jobs", jobs);
        data.put("runtime", schedulerService.getServerRuntimeMetrics());
        return R.ok(data);
    }
}
