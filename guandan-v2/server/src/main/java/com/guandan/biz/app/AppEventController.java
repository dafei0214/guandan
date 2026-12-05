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

import java.math.BigDecimal;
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
    private final SocialService socialService;
    private final NotifyService notifyService;
    private final EventArrangeService arrangeService;
    private final BeanService beanService;

    /** 当前会员在该赛事中的有效报名（本人报名或作为已确认/待确认搭档） */
    private GdEventSignup mySignup(Long eventId, Long uid) {
        return signupService.getOne(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, eventId).eq(GdEventSignup::getStatus, 0)
                .and(w -> w.eq(GdEventSignup::getMemberId, uid).or(x -> x.eq(GdEventSignup::getPartnerId, uid).in(GdEventSignup::getPartnerStatus, 1, 2)))
                .orderByDesc(GdEventSignup::getId).last("limit 1"));
    }

    @Anonymous
    @GetMapping("/events")
    public R<PageResult<GdEvent>> events(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                         @RequestParam(required = false) Integer status,
                                         @RequestParam(required = false) Integer eventTag) {
        LambdaQueryWrapper<GdEvent> qw = new LambdaQueryWrapper<GdEvent>().ne(GdEvent::getStatus, 3)
                .eq(status != null, GdEvent::getStatus, status)
                .eq(eventTag != null, GdEvent::getEventTag, eventTag)
                .orderByAsc(GdEvent::getStatus).orderByDesc(GdEvent::getStartTime);
        Page<GdEvent> p = eventService.page(new Page<>(pageNum, Math.min(pageSize, 50)), qw);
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
        Map<String, Object> mine = null;
        if (u != null && LoginUser.TYPE_APP.equals(u.getUserType())) {
            GdEventSignup s = mySignup(id, u.getUserId());
            boolean leader = s != null && s.getMemberId().equals(u.getUserId());
            e.setSigned(s != null && (leader || Integer.valueOf(2).equals(s.getPartnerStatus())));
            if (s != null) {
                nameHelper.members(new ArrayList<>(List.of(s)), GdEventSignup::getMemberId, GdEventSignup::setMemberName);
                nameHelper.members(new ArrayList<>(List.of(s)), GdEventSignup::getPartnerId, GdEventSignup::setPartnerName);
                mine = new HashMap<>();
                mine.put("signupId", s.getId()); mine.put("role", leader ? "leader" : "partner"); mine.put("teamName", s.getTeamName());
                mine.put("leaderName", s.getMemberName()); mine.put("partnerId", s.getPartnerId()); mine.put("partnerName", s.getPartnerName());
                mine.put("partnerStatus", s.getPartnerStatus() == null ? 0 : s.getPartnerStatus());
            }
        }
        boolean team = !arrangeService.individual(e);
        List<GdEventScore> scores = scoreService.list(new LambdaQueryWrapper<GdEventScore>().eq(GdEventScore::getEventId, id)
                .orderByAsc(GdEventScore::getRanking).orderByDesc(GdEventScore::getPoints).last("limit 50"));
        nameHelper.members(scores, GdEventScore::getMemberId, GdEventScore::setMemberName);
        Map<String, Object> r = new HashMap<>();
        r.put("event", e);
        r.put("scores", scores);
        r.put("mine", mine);
        r.put("teamMode", team);
        return R.ok(r);
    }

    @PostMapping("/events/{id}/signup")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> signup(@PathVariable Long id, @RequestBody(required = false) GdEventSignup body) {
        Long uid = SecurityUtils.userId();
        GdEvent e = eventService.getById(id);
        if (e == null || e.getStatus() != 0) throw new BizException("赛事当前不可报名");
        if (e.getSignupEndTime() != null && e.getSignupEndTime().isBefore(LocalDateTime.now())) throw new BizException("报名已截止");
        if (e.getFeeAmount() != null && e.getFeeAmount().compareTo(BigDecimal.ZERO) > 0) {
            throw new BizException("该赛事为收费赛事（¥" + e.getFeeAmount().stripTrailingZeros().toPlainString() + "），请先下单缴费报名");
        }
        if (mySignup(id, uid) != null) throw new BizException("您已报名该赛事（或已被邀请为搭档）");
        Long partner = body == null ? null : body.getPartnerId();
        if (partner != null) {
            if (arrangeService.individual(e)) throw new BizException("个人赛按积分自动分配搭档，无需组队报名");
            if (partner.equals(uid)) throw new BizException("不能选择自己作为搭档");
            if (!socialService.isFriend(uid, partner)) throw new BizException("只能邀请互相关注的牌友作为搭档");
            if (mySignup(id, partner) != null) throw new BizException("对方已报名该赛事或已与他人组队");
        }
        boolean ok = eventService.update(new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, id).apply("signup_count < max_players").setSql("signup_count = signup_count + 1"));
        if (!ok) throw new BizException("报名名额已满");
        GdEventSignup s = new GdEventSignup();
        s.setEventId(id);
        s.setMemberId(uid);
        s.setStatus(0);
        s.setTeamName(body == null ? null : body.getTeamName());
        s.setPartnerId(partner);
        s.setPartnerStatus(partner == null ? 0 : 1);
        s.setPhone(body == null || body.getPhone() == null ? memberService.getById(uid).getPhone() : body.getPhone());
        signupService.save(s);
        beanService.complete(uid, "EVENT", id, e.getName());
        if (partner != null) {
            GdMember me = memberService.getById(uid);
            notifyService.send(partner, NotifyService.TYPE_EVENT, "搭档组队邀请", me.getNickname() + " 邀请你作为搭档参加【" + e.getName() + "】"
                    + (s.getTeamName() == null || s.getTeamName().isBlank() ? "" : "（队名：" + s.getTeamName() + "）") + "，请在赛事详情中确认", id, true);
            return R.okMsg("报名成功，已通知搭档确认");
        }
        return R.okMsg("报名成功");
    }

    @PostMapping("/events/{id}/cancel")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> cancelSignup(@PathVariable Long id) {
        Long uid = SecurityUtils.userId();
        GdEvent e = eventService.getById(id);
        if (e == null || e.getStatus() != 0) throw new BizException("赛事已开始，无法取消报名");
        GdEventSignup s = mySignup(id, uid);
        if (s == null) throw new BizException("您未报名该赛事");
        if (!s.getMemberId().equals(uid)) throw new BizException("您是搭档，请使用“退出组队”");
        if (Integer.valueOf(1).equals(s.getPayStatus())) {
            throw new BizException("您已缴纳报名费，请在赛事页或“我的订单”提交退款申请");
        }
        if (Integer.valueOf(2).equals(s.getPayStatus())) {
            throw new BizException("您的退费申请正在审核中，请耐心等待");
        }
        boolean ok = signupService.update(new LambdaUpdateWrapper<GdEventSignup>().eq(GdEventSignup::getId, s.getId())
                .eq(GdEventSignup::getStatus, 0).set(GdEventSignup::getStatus, 1));
        if (!ok) throw new BizException("您未报名该赛事");
        if (s.getPartnerId() != null && List.of(1, 2).contains(s.getPartnerStatus()))
            notifyService.send(s.getPartnerId(), NotifyService.TYPE_EVENT, "搭档已取消报名", "你的搭档已取消【" + e.getName() + "】的报名", id, false);
        eventService.update(new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, id).setSql("signup_count = GREATEST(signup_count - 1, 0)"));
        return R.okMsg("已取消报名");
    }

    /** 搭档回应组队邀请：accept=true 确认 / false 拒绝 */
    @PostMapping("/events/{id}/partner")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> partnerRespond(@PathVariable Long id, @RequestParam boolean accept) {
        Long uid = SecurityUtils.userId();
        GdEvent e = eventService.getById(id);
        if (e == null || e.getStatus() != 0) throw new BizException("赛事已开始，无法变更组队");
        GdEventSignup s = signupService.getOne(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, id).eq(GdEventSignup::getStatus, 0)
                .eq(GdEventSignup::getPartnerId, uid).eq(GdEventSignup::getPartnerStatus, 1).last("limit 1"));
        if (s == null) throw new BizException("没有待确认的组队邀请");
        if (accept && signupService.count(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, id).eq(GdEventSignup::getStatus, 0).eq(GdEventSignup::getMemberId, uid)) > 0)
            throw new BizException("您已自行报名该赛事，请先取消报名");
        signupService.update(new LambdaUpdateWrapper<GdEventSignup>().eq(GdEventSignup::getId, s.getId())
                .set(GdEventSignup::getPartnerStatus, accept ? 2 : 3).set(!accept, GdEventSignup::getPartnerId, null));
        GdMember me = memberService.getById(uid);
        notifyService.send(s.getMemberId(), NotifyService.TYPE_EVENT, accept ? "搭档已确认" : "搭档婉拒了邀请",
                me.getNickname() + (accept ? " 已确认与你组队参加【" : " 婉拒了与你组队参加【") + e.getName() + "】" + (accept ? "" : "，你仍以个人名义报名，可重新邀请"), id, false);
        return R.okMsg(accept ? "已确认组队" : "已婉拒");
    }

    /** 已确认的搭档退出组队 */
    @PostMapping("/events/{id}/partner/quit")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> partnerQuit(@PathVariable Long id) {
        Long uid = SecurityUtils.userId();
        GdEvent e = eventService.getById(id);
        if (e == null || e.getStatus() != 0) throw new BizException("赛事已开始，无法退出组队");
        GdEventSignup s = signupService.getOne(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, id).eq(GdEventSignup::getStatus, 0)
                .eq(GdEventSignup::getPartnerId, uid).eq(GdEventSignup::getPartnerStatus, 2).last("limit 1"));
        if (s == null) throw new BizException("您不是该赛事的搭档");
        signupService.update(new LambdaUpdateWrapper<GdEventSignup>().eq(GdEventSignup::getId, s.getId()).set(GdEventSignup::getPartnerId, null).set(GdEventSignup::getPartnerStatus, 0));
        notifyService.send(s.getMemberId(), NotifyService.TYPE_EVENT, "搭档退出组队", memberService.getById(uid).getNickname() + " 退出了【" + e.getName() + "】的组队", id, false);
        return R.okMsg("已退出组队");
    }

    /** 邀请搭档（已报名但还没有搭档或被拒绝时） */
    @PostMapping("/events/{id}/partner/invite")
    @Transactional(rollbackFor = Exception.class)
    public R<Void> partnerInvite(@PathVariable Long id, @RequestParam Long partnerId) {
        Long uid = SecurityUtils.userId();
        GdEvent e = eventService.getById(id);
        if (e == null || e.getStatus() != 0) throw new BizException("赛事已开始，无法变更组队");
        if (arrangeService.individual(e)) throw new BizException("个人赛按积分自动分配搭档，无需组队报名");
        GdEventSignup s = signupService.getOne(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getEventId, id).eq(GdEventSignup::getStatus, 0).eq(GdEventSignup::getMemberId, uid).last("limit 1"));
        if (s == null) throw new BizException("请先报名");
        if (s.getPartnerId() != null && List.of(1, 2).contains(s.getPartnerStatus())) throw new BizException("已有搭档或邀请待确认");
        if (partnerId.equals(uid) || !socialService.isFriend(uid, partnerId)) throw new BizException("只能邀请互相关注的牌友作为搭档");
        if (mySignup(id, partnerId) != null) throw new BizException("对方已报名该赛事或已与他人组队");
        signupService.update(new LambdaUpdateWrapper<GdEventSignup>().eq(GdEventSignup::getId, s.getId()).set(GdEventSignup::getPartnerId, partnerId).set(GdEventSignup::getPartnerStatus, 1));
        notifyService.send(partnerId, NotifyService.TYPE_EVENT, "搭档组队邀请", memberService.getById(uid).getNickname() + " 邀请你作为搭档参加【" + e.getName() + "】，请在赛事详情中确认", id, true);
        return R.okMsg("已发送组队邀请");
    }

    @Anonymous
    @GetMapping("/courses")
    public R<PageResult<GdCourse>> courses(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                           @RequestParam(required = false) Integer courseType) {
        LambdaQueryWrapper<GdCourse> qw = new LambdaQueryWrapper<GdCourse>().ne(GdCourse::getStatus, 3)
                .eq(courseType != null, GdCourse::getCourseType, courseType).orderByAsc(GdCourse::getStatus).orderByDesc(GdCourse::getStartTime);
        Page<GdCourse> p = courseService.page(new Page<>(Math.max(1L, pageNum), Math.min(Math.max(1L, pageSize), 50L)), qw);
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
        Long me = SecurityUtils.userId();
        List<Long> ids = signupService.list(new LambdaQueryWrapper<GdEventSignup>().eq(GdEventSignup::getStatus, 0)
                        .and(w -> w.eq(GdEventSignup::getMemberId, me).or(x -> x.eq(GdEventSignup::getPartnerId, me).in(GdEventSignup::getPartnerStatus, 1, 2))))
                .stream().map(GdEventSignup::getEventId).distinct().toList();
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
