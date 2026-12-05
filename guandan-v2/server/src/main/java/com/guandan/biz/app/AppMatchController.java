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
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;

/** 约搭子：大厅列表 -> 发布约局 -> 详情/报名 -> 我的约局 */
@RestController
@RequestMapping("/api/app/match")
@RequiredArgsConstructor
public class AppMatchController {
    private final GdMatchService matchService;
    private final GdMatchMemberService mmService;
    private final GdMemberService memberService;
    private final MatchBizService matchBizService;
    private final NameHelper nameHelper;
    private final BookingService bookingService;
    private final CreditService creditService;
    private final SocialService socialService;
    private final RecommendService recommendService;
    private final PrivacyService privacyService;

    @lombok.Data
    public static class ResultsBody { private List<SocialService.ResultItem> results; }
    @lombok.Data
    public static class InviteBody { private List<Long> memberIds; }

    @lombok.Data
    public static class AttendBody { private Long memberId; private Integer attend; }

    /** 大厅：按日期、基地、状态筛选 */
    @Anonymous
    @GetMapping("/list")
    public R<PageResult<GdMatch>> list(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                       @RequestParam(required = false) String date, @RequestParam(required = false) Long baseId,
                                       @RequestParam(required = false) Integer status, @RequestParam(required = false) String keyword) {
        LambdaQueryWrapper<GdMatch> qw = new LambdaQueryWrapper<>();
        if (date != null && !date.isBlank()) {
            LocalDate d;
            try { d = LocalDate.parse(date.trim()); }
            catch (java.time.format.DateTimeParseException ex) { throw new BizException("日期格式应为 yyyy-MM-dd"); }
            qw.ge(GdMatch::getStartTime, d.atStartOfDay()).lt(GdMatch::getStartTime, d.plusDays(1).atStartOfDay());
        }
        qw.eq(baseId != null, GdMatch::getBaseId, baseId)
                .like(keyword != null && !keyword.isBlank(), GdMatch::getTitle, keyword);
        if (status != null) qw.eq(GdMatch::getStatus, status); else qw.in(GdMatch::getStatus, 0, 1);
        qw.orderByAsc(GdMatch::getStatus).orderByAsc(GdMatch::getStartTime);
        Page<GdMatch> p = matchService.page(new Page<>(pageNum, Math.min(pageSize, 50)), qw);
        fill(p.getRecords());
        return R.ok(PageResult.of(p));
    }

    @Anonymous
    @GetMapping("/{id}")
    public R<GdMatch> detail(@PathVariable Long id) {
        GdMatch m = matchService.getById(id);
        if (m == null) throw new BizException("约局不存在");
        fill(new ArrayList<>(List.of(m)));
        List<Long> ids = matchBizService.players(id);
        LoginUser u = SecurityUtils.get();
        Long viewerId = (u != null && LoginUser.TYPE_APP.equals(u.getUserType())) ? u.getUserId() : null;
        List<GdMember> players = ids.isEmpty() ? new ArrayList<>() : memberService.list(new LambdaQueryWrapper<GdMember>()
                .select(GdMember::getId, GdMember::getNickname, GdMember::getAvatar, GdMember::getRankLevel,
                        GdMember::getPoints, GdMember::getCreditScore, GdMember::getPrivacyFlags).in(GdMember::getId, ids));
        players.forEach(p -> { privacyService.mask(p, viewerId); p.setPrivacyFlags(null); });
        m.setPlayers(players);
        m.setJoined(viewerId != null && ids.contains(viewerId));
        Map<Long, Integer> att = new HashMap<>();
        Map<Long, Integer> res = new HashMap<>();
        for (GdMatchMember x : mmService.list(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, id).eq(GdMatchMember::getStatus, 0))) {
            att.put(x.getMemberId(), x.getAttend() == null ? 0 : x.getAttend());
            res.put(x.getMemberId(), x.getResult() == null ? 0 : x.getResult());
        }
        m.setAttendance(att);
        m.setResults(res);
        if (Boolean.TRUE.equals(m.getJoined())) m.setReviewed(socialService.reviewedTargets(id, u.getUserId()));
        GdTableBooking bk = bookingService.matchBooking(id);
        if (bk != null) bookingService.fillTable(new ArrayList<>(List.of(bk)));
        m.setBooking(bk);
        return R.ok(m);
    }

    @PostMapping
    public R<GdMatch> create(@RequestBody GdMatch m) { return R.ok(matchBizService.create(m, SecurityUtils.userId())); }

    @PostMapping("/{id}/join")
    public R<Void> join(@PathVariable Long id, @RequestParam(defaultValue = "1") Integer subscribe) {
        matchBizService.join(id, SecurityUtils.userId(), subscribe);
        return R.okMsg(subscribe != 0 ? "报名成功，满员后将通过订阅消息通知您" : "报名成功，满员后可在“消息”中查看通知");
    }

    @PostMapping("/{id}/quit")
    public R<Void> quit(@PathVariable Long id) { matchBizService.quit(id, SecurityUtils.userId()); return R.okMsg("已退出约局"); }

    @PostMapping("/{id}/cancel")
    public R<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String reason) {
        matchBizService.cancel(id, SecurityUtils.userId(), reason);
        return R.okMsg("约局已取消，已通知参与者");
    }

    /** 满员后发起人一键锁桌：自动匹配开局时段的空闲牌桌（可指定 tableId） */
    @PostMapping("/{id}/lockTable")
    public R<GdTableBooking> lockTable(@PathVariable Long id, @RequestParam(required = false) Long tableId) {
        GdTableBooking k = bookingService.lockForMatch(id, SecurityUtils.userId(), tableId);
        bookingService.fillTable(new ArrayList<>(List.of(k)));
        return R.ok("已锁定「" + k.getTableName() + "」" + k.getSlot() + "，已通知全部搭子", k);
    }

    /** 发起人标记成员到场情况：attend 1 已到场 / 2 未到场（爽约扣信用分） */
    @PostMapping("/{id}/attend")
    public R<Void> attend(@PathVariable Long id, @RequestBody AttendBody b) {
        if (b.getMemberId() == null || b.getAttend() == null || (b.getAttend() != 1 && b.getAttend() != 2)) throw new BizException("参数不正确");
        creditService.markAttend(id, SecurityUtils.userId(), b.getMemberId(), b.getAttend());
        return R.okMsg(b.getAttend() == 2 ? "已标记未到场，对方信用分已扣减" : "已标记到场");
    }

    /** 智能推荐：按距离、常约时段、段位、牌友、即将成局综合排序（游客也可用） */
    @Anonymous
    @GetMapping("/recommend")
    public R<List<GdMatch>> recommend(@RequestParam(required = false) java.math.BigDecimal lng, @RequestParam(required = false) java.math.BigDecimal lat,
                                      @RequestParam(defaultValue = "10") int limit) {
        LoginUser u = SecurityUtils.get();
        Long uid = u != null && LoginUser.TYPE_APP.equals(u.getUserType()) ? u.getUserId() : null;
        return R.ok(recommendService.recommend(uid, lng, lat, Math.min(Math.max(limit, 1), 30)));
    }

    /** 发起人登记战绩：results=[{memberId, result: 1胜 2负 3平}] */
    @PostMapping("/{id}/results")
    public R<Void> results(@PathVariable Long id, @RequestBody ResultsBody b) {
        int n = socialService.recordResults(id, SecurityUtils.userId(), b.getResults());
        return R.okMsg("已登记 " + n + " 位成员的战绩");
    }

    /** 局后互评 */
    @PostMapping("/{id}/review")
    public R<Void> review(@PathVariable Long id, @RequestBody SocialService.ReviewBody b) {
        socialService.review(id, SecurityUtils.userId(), b);
        return R.okMsg("评价成功，感谢你的反馈");
    }

    /** 可邀请的牌友 */
    @GetMapping("/{id}/invitable")
    public R<List<Map<String, Object>>> invitable(@PathVariable Long id) { return R.ok(socialService.invitable(id, SecurityUtils.userId())); }

    /** 一键邀请牌友 */
    @PostMapping("/{id}/invite")
    public R<Void> invite(@PathVariable Long id, @RequestBody InviteBody b) {
        int n = socialService.invite(id, SecurityUtils.userId(), b.getMemberIds());
        return R.okMsg("已邀请 " + n + " 位牌友");
    }

    /** 我的约局：type=created 我发起的 / joined 我参与的 */
    @GetMapping("/my")
    public R<PageResult<GdMatch>> my(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "10") long pageSize,
                                     @RequestParam(defaultValue = "joined") String type) {
        Long uid = SecurityUtils.userId();
        LambdaQueryWrapper<GdMatch> qw = new LambdaQueryWrapper<>();
        if ("created".equals(type)) qw.eq(GdMatch::getCreatorId, uid);
        else {
            List<Long> ids = mmService.list(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMemberId, uid).eq(GdMatchMember::getStatus, 0))
                    .stream().map(GdMatchMember::getMatchId).toList();
            if (ids.isEmpty()) return R.ok(PageResult.of(new Page<>(pageNum, pageSize)));
            qw.in(GdMatch::getId, ids);
        }
        qw.orderByDesc(GdMatch::getStartTime);
        Page<GdMatch> p = matchService.page(new Page<>(pageNum, pageSize), qw);
        fill(p.getRecords());
        return R.ok(PageResult.of(p));
    }

    private void fill(List<GdMatch> list) {
        nameHelper.bases(list, GdMatch::getBaseId, GdMatch::setBaseName);
        nameHelper.members(list, GdMatch::getCreatorId, (m, n) -> m.setCreatorName(n == null ? "平台官方" : n));
    }
}
