package com.zhiyi.guandan.controller.biz;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.biz.*;
import com.zhiyi.guandan.entity.sys.SysUser;
import com.zhiyi.guandan.mapper.*;
import com.zhiyi.guandan.service.ComplianceService;
import com.zhiyi.guandan.util.DanUtil;
import com.zhiyi.guandan.util.ExcelUtil;
import com.zhiyi.guandan.util.SortHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/biz")
@RequiredArgsConstructor
public class EventCourseRankController {
    private final GdTournamentMapper tournamentMapper;
    private final GdTournamentSignupMapper tournamentSignupMapper;
    private final GdCourseMapper courseMapper;
    private final GdCourseSignupMapper courseSignupMapper;
    private final GdScoreRecordMapper scoreRecordMapper;
    private final GdBaseMapper baseMapper;
    private final SysUserMapper userMapper;
    private final ComplianceService complianceService;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ==================== 官方赛事管理 ====================
    @GetMapping("/tournaments")
    @RequirePerm("event:list")
    public R<PageResult<GdTournament>> listTournaments(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdTournament> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("title", keyword).or().like("season_name", keyword).or().like("base_name", keyword));
        }
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "startTime", "start_time", "rewardPoints", "reward_points",
                "currentParticipants", "current_participants", "status", "status", "createTime", "create_time"));
        return R.ok(PageResult.of(tournamentMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @GetMapping("/tournaments/{id}")
    public R<GdTournament> tournamentDetail(@PathVariable Long id) {
        GdTournament t = tournamentMapper.selectById(id);
        if (t == null) throw new BusinessException("赛事不存在");
        List<GdTournamentSignup> signups = tournamentSignupMapper.selectList(
                new LambdaQueryWrapper<GdTournamentSignup>()
                        .eq(GdTournamentSignup::getTournamentId, id)
                        .orderByDesc(GdTournamentSignup::getEarnedPoints));
        t.setSignups(signups);
        Long uid = UserContext.getUserId();
        t.setSignedUp(uid != null && signups.stream().anyMatch(s -> uid.equals(s.getUserId())));
        return R.ok(t);
    }

    @PostMapping("/tournaments")
    @RequirePerm("event:add")
    @OperLog(module = "赛事管理", type = "发布赛事", summary = "发布新官方竞技赛程")
    public R<GdTournament> createTournament(@RequestBody GdTournament req) {
        complianceService.validateGreenText(req.getTitle(), req.getDescription(), req.getDanPromotionRule());
        if (req.getBaseId() != null) {
            GdBase b = baseMapper.selectById(req.getBaseId());
            if (b != null) req.setBaseName(b.getBaseName());
        }
        if (req.getCurrentParticipants() == null) req.setCurrentParticipants(0);
        if (req.getStatus() == null) req.setStatus(1);
        if (req.getCoverUrl() == null || req.getCoverUrl().isBlank()) req.setCoverUrl("/images/banner-1.svg");
        req.setCreateTime(LocalDateTime.now());
        tournamentMapper.insert(req);
        return R.ok("官方赛事发布成功", req);
    }

    @PutMapping("/tournaments/{id}")
    @RequirePerm("event:edit")
    @OperLog(module = "赛事管理", type = "修改", summary = "编辑官方赛程信息")
    public R<GdTournament> updateTournament(@PathVariable Long id, @RequestBody GdTournament req) {
        complianceService.validateGreenText(req.getTitle(), req.getDescription(), req.getDanPromotionRule());
        req.setId(id);
        if (req.getBaseId() != null) {
            GdBase b = baseMapper.selectById(req.getBaseId());
            if (b != null) req.setBaseName(b.getBaseName());
        }
        tournamentMapper.updateById(req);
        return R.ok("赛事更新成功", req);
    }

    @DeleteMapping("/tournaments/{id}")
    @RequirePerm("event:delete")
    @OperLog(module = "赛事管理", type = "删除", summary = "删除赛事记录")
    public R<Void> deleteTournament(@PathVariable Long id) {
        tournamentMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @PostMapping("/tournaments/{id}/signup")
    @OperLog(module = "赛事报名", type = "报名", summary = "选手报名参加官方竞技赛事")
    public R<Void> signupTournament(@PathVariable Long id) {
        GdTournament t = tournamentMapper.selectById(id);
        if (t == null) throw new BusinessException("赛事不存在");
        if (t.getCurrentParticipants() >= t.getMaxParticipants()) {
            throw new BusinessException("本场赛事报名名额已满");
        }
        Long uid = UserContext.getUserId();
        if (tournamentSignupMapper.selectCount(new LambdaQueryWrapper<GdTournamentSignup>()
                .eq(GdTournamentSignup::getTournamentId, id).eq(GdTournamentSignup::getUserId, uid)) > 0) {
            throw new BusinessException("您已成功报名本场赛事");
        }
        SysUser u = userMapper.selectById(uid);
        GdTournamentSignup ts = new GdTournamentSignup();
        ts.setTournamentId(id);
        ts.setUserId(uid);
        ts.setUserNickname(u.getNickname());
        ts.setUserDanName(u.getDanName());
        ts.setEarnedPoints(0);
        ts.setRankNo(0);
        ts.setStatus(1);
        ts.setCreateTime(LocalDateTime.now());
        tournamentSignupMapper.insert(ts);

        t.setCurrentParticipants(t.getCurrentParticipants() + 1);
        tournamentMapper.updateById(t);
        return R.ok("赛事报名成功！请准时前往「" + t.getBaseName() + "」签到参赛", null);
    }

    @GetMapping("/tournaments/export")
    @RequirePerm("event:export")
    public void exportTournaments(HttpServletResponse response) throws IOException {
        List<GdTournament> list = tournamentMapper.selectList(new QueryWrapper<GdTournament>().orderByDesc("create_time"));
        List<String> headers = List.of("ID", "赛事名称", "赛季", "承办基地", "开赛时间", "报名/上限", "奖励积分", "状态", "提交时间");
        List<List<Object>> rows = list.stream().map(t -> List.<Object>of(
                t.getId(), t.getTitle(), Objects.toString(t.getSeasonName(), ""), Objects.toString(t.getBaseName(), ""),
                t.getStartTime() != null ? t.getStartTime().format(FMT) : "",
                t.getCurrentParticipants() + "/" + t.getMaxParticipants(), t.getRewardPoints(),
                t.getStatus() == 1 ? "报名中" : (t.getStatus() == 2 ? "进行中" : (t.getStatus() == 3 ? "已结束" : "筹备中")),
                t.getCreateTime() != null ? t.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "官方赛事台账", "官方赛事", headers, rows);
    }

    // ==================== 官方认证课程管理 ====================
    @GetMapping("/courses")
    @RequirePerm("course:list")
    public R<PageResult<GdCourse>> listCourses(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdCourse> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("title", keyword).or().like("instructor", keyword).or().like("base_name", keyword));
        }
        if (category != null && !category.isBlank()) qw.eq("category", category);
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "scheduleTime", "schedule_time", "lessonHours", "lesson_hours",
                "currentStudents", "current_students", "status", "status", "createTime", "create_time"));
        return R.ok(PageResult.of(courseMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @GetMapping("/courses/{id}")
    public R<GdCourse> courseDetail(@PathVariable Long id) {
        GdCourse c = courseMapper.selectById(id);
        if (c == null) throw new BusinessException("课程不存在");
        Long uid = UserContext.getUserId();
        c.setSignedUp(uid != null && courseSignupMapper.selectCount(new LambdaQueryWrapper<GdCourseSignup>()
                .eq(GdCourseSignup::getCourseId, id).eq(GdCourseSignup::getUserId, uid)) > 0);
        return R.ok(c);
    }

    @PostMapping("/courses")
    @RequirePerm("course:add")
    @OperLog(module = "课程管理", type = "发布课程", summary = "发布新官方认证培训课程")
    public R<GdCourse> createCourse(@RequestBody GdCourse req) {
        complianceService.validateGreenText(req.getTitle(), req.getSummary());
        if (req.getBaseId() != null) {
            GdBase b = baseMapper.selectById(req.getBaseId());
            if (b != null) req.setBaseName(b.getBaseName());
        }
        if (req.getCurrentStudents() == null) req.setCurrentStudents(0);
        if (req.getStatus() == null) req.setStatus(1);
        if (req.getCoverUrl() == null || req.getCoverUrl().isBlank()) req.setCoverUrl("/images/course-1.svg");
        req.setCreateTime(LocalDateTime.now());
        courseMapper.insert(req);
        return R.ok("认证课程发布成功", req);
    }

    @PutMapping("/courses/{id}")
    @RequirePerm("course:edit")
    @OperLog(module = "课程管理", type = "修改", summary = "编辑认证课程信息")
    public R<GdCourse> updateCourse(@PathVariable Long id, @RequestBody GdCourse req) {
        complianceService.validateGreenText(req.getTitle(), req.getSummary());
        req.setId(id);
        if (req.getBaseId() != null) {
            GdBase b = baseMapper.selectById(req.getBaseId());
            if (b != null) req.setBaseName(b.getBaseName());
        }
        courseMapper.updateById(req);
        return R.ok("课程更新成功", req);
    }

    @DeleteMapping("/courses/{id}")
    @RequirePerm("course:delete")
    @OperLog(module = "课程管理", type = "删除", summary = "删除认证课程")
    public R<Void> deleteCourse(@PathVariable Long id) {
        courseMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @PostMapping("/courses/{id}/signup")
    @OperLog(module = "课程报名", type = "报名", summary = "学员报名官方认证课程")
    public R<Void> signupCourse(@PathVariable Long id) {
        GdCourse c = courseMapper.selectById(id);
        if (c == null) throw new BusinessException("课程不存在");
        if (c.getCurrentStudents() >= c.getMaxStudents()) {
            throw new BusinessException("本期课程名额已满");
        }
        Long uid = UserContext.getUserId();
        if (courseSignupMapper.selectCount(new LambdaQueryWrapper<GdCourseSignup>()
                .eq(GdCourseSignup::getCourseId, id).eq(GdCourseSignup::getUserId, uid)) > 0) {
            throw new BusinessException("您已报名该认证课程");
        }
        GdCourseSignup cs = new GdCourseSignup();
        cs.setCourseId(id);
        cs.setUserId(uid);
        cs.setUserNickname(UserContext.getNickname());
        cs.setCreateTime(LocalDateTime.now());
        courseSignupMapper.insert(cs);

        c.setCurrentStudents(c.getCurrentStudents() + 1);
        courseMapper.updateById(c);
        return R.ok("课程报名成功！开课前将提醒您前往授课基地", null);
    }

    @GetMapping("/courses/export")
    @RequirePerm("course:export")
    public void exportCourses(HttpServletResponse response) throws IOException {
        List<GdCourse> list = courseMapper.selectList(new QueryWrapper<GdCourse>().orderByDesc("create_time"));
        List<String> headers = List.of("ID", "认证课程名称", "分类", "讲师", "授课基地", "开课时间", "课时", "报名/上限", "状态", "提交时间");
        List<List<Object>> rows = list.stream().map(c -> List.<Object>of(
                c.getId(), c.getTitle(), c.getCategory(), c.getInstructor(), Objects.toString(c.getBaseName(), ""),
                c.getScheduleTime() != null ? c.getScheduleTime().format(FMT) : "", c.getLessonHours(),
                c.getCurrentStudents() + "/" + c.getMaxStudents(),
                c.getStatus() == 1 ? "招生中" : (c.getStatus() == 2 ? "授课中" : "已结课"),
                c.getCreateTime() != null ? c.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "官方认证课程台账", "认证课程", headers, rows);
    }

    // ==================== 竞技积分与段位管理（含批量导入模板/导入/导出） ====================
    @GetMapping("/scores")
    @RequirePerm("rank:list")
    public R<PageResult<GdScoreRecord>> listScores(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String afterDan,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdScoreRecord> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("user_nickname", keyword).or().like("tournament_title", keyword).or().like("reason", keyword));
        }
        if (afterDan != null && !afterDan.isBlank()) qw.eq("after_dan", afterDan);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "changePoints", "change_points", "afterPoints", "after_points", "createTime", "create_time"));
        return R.ok(PageResult.of(scoreRecordMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/scores")
    @RequirePerm("rank:add")
    @Transactional(rollbackFor = Exception.class)
    @OperLog(module = "积分段位", type = "成绩录入", summary = "录入选手比赛积分并评定最新段位")
    public R<GdScoreRecord> addScore(@RequestBody ScoreAdjustReq req) {
        SysUser u = userMapper.selectById(req.getUserId());
        if (u == null) throw new BusinessException("选手不存在");
        int delta = req.getChangePoints() == null ? 0 : req.getChangePoints();
        int newPoints = Math.max(0, (u.getTotalPoints() == null ? 0 : u.getTotalPoints()) + delta);
        String beforeDan = u.getDanName();
        int newDanLevel = req.getTargetDanLevel() != null ? req.getTargetDanLevel() : DanUtil.calcDanByPoints(newPoints);
        String afterDan = DanUtil.getDanName(newDanLevel);

        u.setTotalPoints(newPoints);
        u.setDanLevel(newDanLevel);
        u.setDanName(afterDan);
        u.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(u);

        GdScoreRecord sr = new GdScoreRecord();
        sr.setUserId(u.getId());
        sr.setUserNickname(u.getNickname());
        sr.setTournamentId(req.getTournamentId());
        sr.setTournamentTitle(req.getTournamentTitle() != null && !req.getTournamentTitle().isBlank() ? req.getTournamentTitle() : "官方定级成绩录入");
        sr.setChangePoints(delta);
        sr.setAfterPoints(newPoints);
        sr.setBeforeDan(beforeDan);
        sr.setAfterDan(afterDan);
        sr.setReason(req.getReason() != null ? req.getReason() : "管理员录入竞技积分与段位评定");
        sr.setOperatorName(UserContext.getUsername());
        sr.setCreateTime(LocalDateTime.now());
        scoreRecordMapper.insert(sr);
        return R.ok("积分与段位录入成功！当前段位：" + afterDan + "，总积分：" + newPoints, sr);
    }

    @DeleteMapping("/scores/{id}")
    @RequirePerm("rank:delete")
    @OperLog(module = "积分段位", type = "删除", summary = "删除积分变动记录")
    public R<Void> deleteScore(@PathVariable Long id) {
        scoreRecordMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/scores/template")
    @RequirePerm("rank:import")
    public void scoreTemplate(HttpServletResponse response) throws IOException {
        List<String> headers = List.of("选手账号(必填)", "赛事名称", "本次获得积分(必填)", "目标段位数值(1-10可空自动算)", "评定说明");
        List<List<Object>> sample = List.of(
                List.of("player01", "2026华东城市掼蛋竞技公开赛", 180, "", "进入十六强奖励积分"),
                List.of("player02", "2026华东城市掼蛋竞技公开赛", 240, 7, "进入八强并晋升竞技七段")
        );
        ExcelUtil.writeExcel(response, "赛事积分批量导入模板", "积分导入模板", headers, sample);
    }

    @PostMapping("/scores/import")
    @RequirePerm("rank:import")
    @Transactional(rollbackFor = Exception.class)
    @OperLog(module = "积分段位", type = "批量导入", summary = "Excel批量导入选手赛事积分与段位")
    public R<Map<String, Object>> importScores(@RequestParam("file") MultipartFile file) throws IOException {
        List<List<String>> rows = ExcelUtil.readExcel(file);
        int success = 0;
        for (List<String> r : rows) {
            if (r.size() < 3 || r.get(0).isBlank()) continue;
            SysUser u = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, r.get(0).trim()));
            if (u == null) continue;
            ScoreAdjustReq req = new ScoreAdjustReq();
            req.setUserId(u.getId());
            req.setTournamentTitle(r.get(1).isBlank() ? "Excel批量成绩导入" : r.get(1));
            req.setChangePoints(Integer.parseInt(r.get(2)));
            if (r.size() > 3 && !r.get(3).isBlank()) req.setTargetDanLevel(Integer.parseInt(r.get(3)));
            req.setReason(r.size() > 4 && !r.get(4).isBlank() ? r.get(4) : "Excel批量成绩录入");
            addScore(req);
            success++;
        }
        return R.ok("批量成绩导入完成，共更新 " + success + " 位选手积分与段位", Map.of("success", success));
    }

    @GetMapping("/scores/export")
    @RequirePerm("rank:export")
    public void exportScores(HttpServletResponse response) throws IOException {
        List<GdScoreRecord> list = scoreRecordMapper.selectList(new QueryWrapper<GdScoreRecord>().orderByDesc("create_time"));
        List<String> headers = List.of("流水ID", "选手昵称", "赛事名称", "积分变动", "变动后积分", "原段位", "现段位", "说明", "操作人", "提交时间");
        List<List<Object>> rows = list.stream().map(s -> List.<Object>of(
                s.getId(), s.getUserNickname(), Objects.toString(s.getTournamentTitle(), ""),
                s.getChangePoints(), s.getAfterPoints(), Objects.toString(s.getBeforeDan(), ""),
                Objects.toString(s.getAfterDan(), ""), Objects.toString(s.getReason(), ""),
                Objects.toString(s.getOperatorName(), ""), s.getCreateTime() != null ? s.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "选手竞技积分与段位流水", "积分流水", headers, rows);
    }

    @Data
    public static class ScoreAdjustReq {
        private Long userId;
        private Long tournamentId;
        private String tournamentTitle;
        private Integer changePoints;
        private Integer targetDanLevel;
        private String reason;
    }
}
