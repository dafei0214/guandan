package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/** 掼蛋陪打：浏览陪打师、预约、支付、取消、评价；陪打师入驻与工作台 */
@RestController
@RequestMapping("/api/app/coach")
@RequiredArgsConstructor
public class AppCoachController {
    private final CoachService coachService;
    private final GdCoachService gdCoachService;
    private final GdCoachBookingService bookingService;
    private final GdMemberService memberService;
    private final PrivacyService privacyService;
    private final PaymentGuard paymentGuard;

    @Data public static class BookBody { private Long coachId; private LocalDate date; private String startTime; private Integer hours; private String area; private String address; private String phone; private String remark; }
    @Data public static class ReasonBody { private String reason; }
    @Data public static class ReviewBody { private Integer rating; private String review; }
    @Data public static class OpenBody { private Boolean open; }

    private static Long viewer() {
        LoginUser u = SecurityUtils.get();
        return u != null && LoginUser.TYPE_APP.equals(u.getUserType()) ? u.getUserId() : null;
    }

    @Anonymous
    @GetMapping("/levels")
    public R<List<GdCoachLevel>> levels() { return R.ok(coachService.levels()); }

    @Anonymous
    @GetMapping("/list")
    public R<PageResult<GdCoach>> list(@RequestParam(required = false) Integer level, @RequestParam(required = false) String keyword, @RequestParam(required = false) String city,
                                       @RequestParam(defaultValue = "rating") String sort, @RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize) {
        LambdaQueryWrapper<GdCoach> q = new LambdaQueryWrapper<GdCoach>().eq(GdCoach::getStatus, CoachService.C_ACTIVE).isNotNull(GdCoach::getLevel)
                .eq(level != null, GdCoach::getLevel, level).eq(city != null && !city.isBlank(), GdCoach::getCity, city)
                .and(keyword != null && !keyword.isBlank(), w -> w.like(GdCoach::getName, keyword).or().like(GdCoach::getAreas, keyword).or().like(GdCoach::getSkills, keyword).or().like(GdCoach::getTalents, keyword))
                .orderByDesc(GdCoach::getRecommend);
        switch (sort) {
            case "orders" -> q.orderByDesc(GdCoach::getOrderCount);
            case "priceAsc" -> q.orderByAsc(GdCoach::getLevel);
            case "priceDesc" -> q.orderByDesc(GdCoach::getLevel);
            default -> q.orderByDesc(GdCoach::getRating).orderByDesc(GdCoach::getOrderCount);
        }
        Page<GdCoach> p = gdCoachService.page(new Page<>(Math.max(1L, pageNum), Math.min(Math.max(1L, pageSize), 50L)), q.orderByAsc(GdCoach::getSort).orderByAsc(GdCoach::getId));
        coachService.fill(p.getRecords());
        Long me = viewer();
        if (!p.getRecords().isEmpty()) {
            Set<Long> mids = p.getRecords().stream().map(GdCoach::getMemberId).filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet());
            Map<Long, Integer> flagMap = mids.isEmpty() ? Map.of() : memberService.listByIds(mids).stream()
                    .collect(java.util.stream.Collectors.toMap(GdMember::getId, m -> m.getPrivacyFlags() == null ? PrivacyService.DEFAULT_FLAGS : m.getPrivacyFlags(), (a, b) -> a));
            for (GdCoach c : p.getRecords()) {
                if (me != null && me.equals(c.getMemberId())) continue;
                Integer flags = flagMap.get(c.getMemberId());
                if (PrivacyService.hidden(flags, PrivacyService.PHOTOS)) c.setPhotos(null);
                if (PrivacyService.hidden(flags, PrivacyService.BASIC)) { c.setGender(null); c.setCity(null); }
            }
        }
        return R.ok(PageResult.of(p));
    }

    /** 个人主页：资料、战绩、能力、可预约时间、收费标准、最近评价 */
    @Anonymous
    @GetMapping("/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        GdCoach c = coachService.coach(id);
        Long me = viewer();
        boolean mine = me != null && me.equals(c.getMemberId());
        if (!mine && (c.getStatus() != CoachService.C_ACTIVE && c.getStatus() != CoachService.C_PAUSED)) throw new BizException("该陪打师暂未开放主页");
        coachService.fill(new ArrayList<>(List.of(c)));
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("coach", c);
        r.put("level", c.getLevel() == null ? null : coachService.level(c.getLevel()));
        GdMember m = memberService.getById(c.getMemberId());
        Map<String, Object> stats = new LinkedHashMap<>();
        if (m != null && (mine || privacyService.visible(m.getId(), PrivacyService.RECORDS, me))) {
            stats.put("rankLevel", m.getRankLevel()); stats.put("points", m.getPoints()); stats.put("matchCount", m.getMatchCount()); stats.put("creditScore", m.getCreditScore());
        }
        r.put("stats", stats);
        if (!mine && !privacyService.visible(c.getMemberId(), PrivacyService.PHOTOS, me)) c.setPhotos(null);
        List<GdCoachBooking> reviews = bookingService.list(new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getCoachId, id).isNotNull(GdCoachBooking::getRating)
                .orderByDesc(GdCoachBooking::getReviewTime).last("limit 10"));
        coachService.fillBookings(reviews);
        List<Map<String, Object>> rv = new ArrayList<>();
        for (GdCoachBooking b : reviews) {
            String n = b.getMemberName() == null ? "牌友" : b.getMemberName();
            rv.add(Map.of("name", n.length() <= 1 ? n + "*" : n.charAt(0) + "**", "rating", b.getRating(), "review", b.getReview() == null ? "" : b.getReview(),
                    "time", b.getReviewTime(), "hours", b.getHours()));
        }
        r.put("reviews", rv);
        r.put("mine", mine);
        return R.ok(r);
    }

    @Anonymous
    @GetMapping("/{id}/busy")
    public R<List<Map<String, Object>>> busy(@PathVariable Long id, @RequestParam LocalDate date) { return R.ok(coachService.busy(id, date)); }

    // ==================== 会员预约 ====================
    @PostMapping("/bookings")
    public R<GdCoachBooking> book(@RequestBody BookBody b) {
        return R.ok("已提交预约，请完成支付", coachService.book(SecurityUtils.userId(), b.getCoachId(), b.getDate(), b.getStartTime(), b.getHours(), b.getArea(), b.getAddress(), b.getPhone(), b.getRemark()));
    }

    /** channel：1 模拟支付 / 4 余额 */
    @PostMapping("/bookings/{bookingNo}/pay")
    public R<GdCoachBooking> pay(@PathVariable String bookingNo, @RequestParam(defaultValue = "1") int channel) {
        paymentGuard.assertChannelAllowed(channel);
        return R.ok("支付成功，等待陪打师确认", coachService.pay(bookingNo, SecurityUtils.userId(), channel));
    }

    @GetMapping("/my/bookings")
    public R<PageResult<GdCoachBooking>> myBookings(@RequestParam(required = false) Integer status, @RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize) {
        Page<GdCoachBooking> p = bookingService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getMemberId, SecurityUtils.userId())
                .eq(status != null, GdCoachBooking::getStatus, status).orderByDesc(GdCoachBooking::getId));
        coachService.fillBookings(p.getRecords());
        return R.ok(PageResult.of(p));
    }

    @PostMapping("/bookings/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id, @RequestBody(required = false) ReasonBody b) {
        coachService.cancelByMember(id, SecurityUtils.userId(), b == null ? null : b.getReason());
        return R.okMsg("已取消，已付款项将全额退回");
    }

    @PostMapping("/bookings/{id}/finish")
    public R<Void> finishByMember(@PathVariable Long id) { coachService.finish(id, SecurityUtils.userId(), false); return R.okMsg("已确认完成"); }

    @PostMapping("/bookings/{id}/review")
    public R<Void> review(@PathVariable Long id, @RequestBody ReviewBody b) { coachService.review(id, SecurityUtils.userId(), b.getRating(), b.getReview()); return R.okMsg("感谢你的评价"); }

    // ==================== 陪打师：入驻与工作台 ====================
    @GetMapping("/me")
    public R<GdCoach> me() {
        GdCoach c = coachService.byMember(SecurityUtils.userId());
        if (c != null) coachService.fill(new ArrayList<>(List.of(c)));
        return R.ok(c);
    }

    @PostMapping("/apply")
    public R<GdCoach> apply(@RequestBody GdCoach in) {
        GdCoach c = coachService.apply(SecurityUtils.userId(), in);
        return R.ok(c.getStatus() == CoachService.C_PENDING ? "已提交，平台审核后即可接单" : "资料已更新", c);
    }

    @PutMapping("/me/open")
    public R<Void> open(@RequestBody OpenBody b) { coachService.setOpen(SecurityUtils.userId(), Boolean.TRUE.equals(b.getOpen())); return R.okMsg(Boolean.TRUE.equals(b.getOpen()) ? "已恢复接单" : "已暂停接单"); }

    @GetMapping("/me/bookings")
    public R<PageResult<GdCoachBooking>> coachBookings(@RequestParam(required = false) Integer status, @RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "20") long pageSize) {
        GdCoach c = coachService.byMember(SecurityUtils.userId());
        if (c == null) throw new BizException("你还不是陪打师");
        Page<GdCoachBooking> p = bookingService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getCoachId, c.getId())
                .ne(GdCoachBooking::getStatus, CoachService.B_UNPAID).eq(status != null, GdCoachBooking::getStatus, status)
                .orderByAsc(status != null && (status == CoachService.B_WAIT || status == CoachService.B_CONFIRMED), GdCoachBooking::getBookDate)
                .orderByDesc(GdCoachBooking::getId));
        coachService.fillBookings(p.getRecords());
        return R.ok(PageResult.of(p));
    }

    @PostMapping("/me/bookings/{id}/confirm")
    public R<Void> confirm(@PathVariable Long id) { coachService.confirm(id, SecurityUtils.userId()); return R.okMsg("已确认，请按时到场"); }

    @PostMapping("/me/bookings/{id}/reject")
    public R<Void> reject(@PathVariable Long id, @RequestBody(required = false) ReasonBody b) { coachService.reject(id, SecurityUtils.userId(), b == null ? null : b.getReason()); return R.okMsg("已拒绝，款项已退回牌友"); }

    @PostMapping("/me/bookings/{id}/finish")
    public R<Void> finish(@PathVariable Long id) { coachService.finish(id, SecurityUtils.userId(), true); return R.okMsg("已完成"); }
}
