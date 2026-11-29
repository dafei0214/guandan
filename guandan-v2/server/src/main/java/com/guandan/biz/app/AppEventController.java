package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 赛事与认证课程 */
@RestController
@RequestMapping("/api/app")
@RequiredArgsConstructor
public class AppEventController {
    private final GdEventService eventService;
    private final GdEventSignupService signupService;
    private final GdEventScoreService scoreService;
    private final GdCourseService courseService;
    private final GdCourseSignupService courseSignupService;
    private final GdMemberService memberService;
    private final NameHelper nameHelper;

    @Anonymous
    @GetMapping("/events")
    public R<PageResult<GdEvent>> events(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                         @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<GdEvent> qw = new LambdaQueryWrapper<GdEvent>().ne(GdEvent::getStatus, 3)
                .eq(status != null, GdEvent::getStatus, status).orderByAsc(GdEvent::getStatus).orderByDesc(GdEvent::getStartTime);
        Page<GdEvent> p = eventService.page(new Page<>(pageNum, pageSize), qw);
        nameHelper.bases(p.getRecords(), GdEvent::getBaseId, GdEvent::setBaseName);
        return R.ok(PageResult.of(p));
    }

    @Anonymous
    @GetMapping("/events/{id}")
    public R<Map<String, Object>> event(@PathVariable Long id) {
        GdEvent e = eventService.getById(id);
        if (e == null) throw new BizException("赛事不存在");
        nameHelper.bases(new ArrayList<>(List.of(e)), GdEvent::getBaseId, GdEvent::setBaseName);
        LoginUser u = SecurityUtils.get();
        e.setSigned(u != null && LoginUser.TYPE_APP.equals(u.getUserType()) && signupService.count(new LambdaQueryWrapper<GdEventSignup>()
                .eq(GdEventSignup::getEventId, id).eq(GdEventSignup::getMemberId, u.getUserId()).eq(GdEventSignup::getStatus, 0)) > 0);
        List<GdEventScore> scores = scoreService.list(new LambdaQueryWrapper<GdEventScore>().eq(GdEventScore::getEventId, id)
                .orderByAsc(GdEventScore::getRanking).orderByDesc(GdEventScore::getPoints).last("limit 50"));
        nameHelper.members(scores, GdEventScore::getMemberId, GdEventScore::setMemberName);
        Map<String, Object> r = new HashMap<>();
        r.put("event", e);
        r.put("scores", scores);
        return R.ok(r);
    }

    @PostMapping("/events/{id}/signup")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> signup(@PathVariable Long id, @RequestBody(required = false) GdEventSignup body) {
        Long uid = SecurityUtils.userId();
        GdEvent e = eventService.getById(id);
        if (e == null || e.getStatus() != 0) throw new BizException("赛事当前不可报名");
        if (e.getSignupEndTime() != null && e.getSignupEndTime().isBefore(LocalDateTime.now())) throw new BizException("报名已截止");
        if (signupService.count(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, id).eq(GdEventSignup::getMemberId, uid).eq(GdEventSignup::getStatus, 0)) > 0)
            throw new BizException("您已报名该赛事");
        boolean ok = eventService.update(new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, id).apply("signup_count < max_players").setSql("signup_count = signup_count + 1"));
        if (!ok) throw new BizException("报名名额已满");
        GdEventSignup s = new GdEventSignup();
        s.setEventId(id);
        s.setMemberId(uid);
        s.setStatus(0);
        s.setTeamName(body == null ? null : body.getTeamName());
        s.setPhone(body == null || body.getPhone() == null ? memberService.getById(uid).getPhone() : body.getPhone());
        signupService.save(s);
        return R.okMsg("报名成功");
    }

    @PostMapping("/events/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancelSignup(@PathVariable Long id) {
        Long uid = SecurityUtils.userId();
        GdEvent e = eventService.getById(id);
        if (e == null || e.getStatus() != 0) throw new BizException("赛事已开始，无法取消报名");
        boolean ok = signupService.update(new LambdaUpdateWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, id).eq(GdEventSignup::getMemberId, uid)
                .eq(GdEventSignup::getStatus, 0).set(GdEventSignup::getStatus, 1));
        if (!ok) throw new BizException("您未报名该赛事");
        eventService.update(new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, id).setSql("signup_count = GREATEST(signup_count - 1, 0)"));
        return R.okMsg("已取消报名");
    }

    @Anonymous
    @GetMapping("/courses")
    public R<PageResult<GdCourse>> courses(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                           @RequestParam(required = false) Integer courseType) {
        LambdaQueryWrapper<GdCourse> qw = new LambdaQueryWrapper<GdCourse>().ne(GdCourse::getStatus, 3)
                .eq(courseType != null, GdCourse::getCourseType, courseType).orderByAsc(GdCourse::getStatus).orderByDesc(GdCourse::getStartTime);
        Page<GdCourse> p = courseService.page(new Page<>(pageNum, pageSize), qw);
        nameHelper.bases(p.getRecords(), GdCourse::getBaseId, GdCourse::setBaseName);
        return R.ok(PageResult.of(p));
    }

    @Anonymous
    @GetMapping("/courses/{id}")
    public R<GdCourse> course(@PathVariable Long id) {
        GdCourse c = courseService.getById(id);
        if (c == null) throw new BizException("课程不存在");
        nameHelper.bases(new ArrayList<>(List.of(c)), GdCourse::getBaseId, GdCourse::setBaseName);
        LoginUser u = SecurityUtils.get();
        c.setSigned(u != null && LoginUser.TYPE_APP.equals(u.getUserType()) && courseSignupService.count(new LambdaQueryWrapper<GdCourseSignup>()
                .eq(GdCourseSignup::getCourseId, id).eq(GdCourseSignup::getMemberId, u.getUserId()).ne(GdCourseSignup::getStatus, 1)) > 0);
        return R.ok(c);
    }

    @PostMapping("/courses/{id}/signup")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> courseSignup(@PathVariable Long id) {
        Long uid = SecurityUtils.userId();
        GdCourse c = courseService.getById(id);
        if (c == null || c.getStatus() != 0) throw new BizException("课程当前不可报名");
        if (courseSignupService.count(new LambdaQueryWrapper<GdCourseSignup>().eq(GdCourseSignup::getCourseId, id).eq(GdCourseSignup::getMemberId, uid).ne(GdCourseSignup::getStatus, 1)) > 0)
            throw new BizException("您已报名该课程");
        boolean ok = courseService.update(new LambdaUpdateWrapper<GdCourse>().eq(GdCourse::getId, id).apply("signup_count < capacity").setSql("signup_count = signup_count + 1"));
        if (!ok) throw new BizException("课程名额已满");
        GdCourseSignup s = new GdCourseSignup();
        s.setCourseId(id);
        s.setMemberId(uid);
        s.setPhone(memberService.getById(uid).getPhone());
        s.setStatus(0);
        courseSignupService.save(s);
        return R.okMsg("报名成功");
    }

    @GetMapping("/my/events")
    public R<PageResult<GdEvent>> myEvents(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize) {
        List<Long> ids = signupService.list(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getMemberId, SecurityUtils.userId()).eq(GdEventSignup::getStatus, 0))
                .stream().map(GdEventSignup::getEventId).toList();
        if (ids.isEmpty()) return R.ok(PageResult.of(new Page<>(pageNum, pageSize)));
        Page<GdEvent> p = eventService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdEvent>().in(GdEvent::getId, ids).orderByDesc(GdEvent::getStartTime));
        nameHelper.bases(p.getRecords(), GdEvent::getBaseId, GdEvent::setBaseName);
        return R.ok(PageResult.of(p));
    }

    @GetMapping("/my/courses")
    public R<PageResult<GdCourse>> myCourses(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize) {
        List<Long> ids = courseSignupService.list(new LambdaQueryWrapper<GdCourseSignup>().eq(GdCourseSignup::getMemberId, SecurityUtils.userId()).ne(GdCourseSignup::getStatus, 1))
                .stream().map(GdCourseSignup::getCourseId).toList();
        if (ids.isEmpty()) return R.ok(PageResult.of(new Page<>(pageNum, pageSize)));
        Page<GdCourse> p = courseService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdCourse>().in(GdCourse::getId, ids).orderByDesc(GdCourse::getStartTime));
        nameHelper.bases(p.getRecords(), GdCourse::getBaseId, GdCourse::setBaseName);
        return R.ok(PageResult.of(p));
    }
}
