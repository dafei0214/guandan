package com.guandan.biz.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.crud.BaseCrudController;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 约局管理 */
@RestController
@RequestMapping("/api/admin/gd/match")
@RequiredArgsConstructor
public class MatchController extends BaseCrudController<GdMatchService, GdMatch> {
    @Override public String permPrefix() { return "gd:match"; }
    @Override protected String scopeColumn() { return "base_id"; }
    @Override public String moduleName() { return "约局管理"; }
    private final NameHelper nameHelper;
    private final BookingService bookingService;
    private final MatchBizService matchBizService;
    private final GdMemberService memberService;
    private final GdMatchMemberService matchMemberService;
    private final GdMessageService messageService;

    @Override
    protected void fill(List<GdMatch> list) {
        nameHelper.bases(list, GdMatch::getBaseId, GdMatch::setBaseName);
        nameHelper.members(list, GdMatch::getCreatorId, (m, n) -> m.setCreatorName(n == null ? "平台发起" : n));
        if (list.size() == 1) {
            GdMatch m = list.get(0);
            List<GdMatchMember> mms = matchMemberService.list(new LambdaQueryWrapper<GdMatchMember>().eq(GdMatchMember::getMatchId, m.getId())
                    .eq(GdMatchMember::getStatus, 0).orderByAsc(GdMatchMember::getId));
            List<Long> ids = mms.stream().map(GdMatchMember::getMemberId).toList();
            List<GdMember> members = ids.isEmpty() ? new ArrayList<>() : memberService.listByIds(ids);
            m.setPlayers(members);
            Map<Long, GdMember> mm = new HashMap<>();
            members.forEach(x -> mm.put(x.getId(), x));
            Map<Long, GdMessage> notice = new HashMap<>();
            if (!ids.isEmpty()) messageService.list(new LambdaQueryWrapper<GdMessage>().eq(GdMessage::getBizId, m.getId())
                    .eq(GdMessage::getMsgType, NotifyService.TYPE_MATCH_FULL).eq(GdMessage::getTitle, "约局满员通知").in(GdMessage::getMemberId, ids))
                    .forEach(x -> notice.put(x.getMemberId(), x));
            List<Map<String, Object>> details = new ArrayList<>();
            for (GdMatchMember x : mms) {
                GdMember mem = mm.get(x.getMemberId());
                GdMessage n = notice.get(x.getMemberId());
                Map<String, Object> d = new LinkedHashMap<>();
                d.put("memberId", x.getMemberId());
                d.put("nickname", mem == null ? "-" : mem.getNickname());
                d.put("phone", mem == null ? "" : mem.getPhone());
                d.put("rankLevel", mem == null ? null : mem.getRankLevel());
                d.put("isCreator", x.getMemberId().equals(m.getCreatorId()));
                d.put("joinTime", x.getCreateTime());
                d.put("subscribe", x.getSubscribe() == null ? 1 : x.getSubscribe());
                d.put("noticeTime", n == null ? null : n.getCreateTime());
                d.put("wxStatus", n == null ? null : n.getWxStatus());
                d.put("attend", x.getAttend() == null ? 0 : x.getAttend());
                d.put("result", x.getResult() == null ? 0 : x.getResult());
                d.put("resultPoints", x.getResultPoints());
                d.put("creditScore", mem == null || mem.getCreditScore() == null ? 100 : mem.getCreditScore());
                details.add(d);
            }
            m.setPlayerDetails(details);
            m.setBooking(bookingService.matchBooking(m.getId()));
            if (m.getBooking() != null) bookingService.fillTable(new ArrayList<>(List.of(m.getBooking())));
        }
    }

    @Override
    @PostMapping
    @Perm("@:add")
    @Log(title = "约局管理", type = Log.BizType.INSERT)
    public R<GdMatch> add(@RequestBody GdMatch m) { return R.ok(matchBizService.create(m, null)); }

    @Override
    protected void beforeSave(GdMatch m, boolean isAdd) {
        m.setJoinedCount(null);
        m.setCreatorId(null);
    }

    @PutMapping("/cancel/{id}")
    @Perm("@:edit")
    @Log(title = "约局管理", type = Log.BizType.UPDATE)
    public R<Void> cancel(@PathVariable Long id, @RequestParam(required = false) String reason) {
        matchBizService.cancel(id, null, reason == null ? "平台取消" : reason);
        return R.okMsg("约局已取消，并已通知参与者");
    }
}
