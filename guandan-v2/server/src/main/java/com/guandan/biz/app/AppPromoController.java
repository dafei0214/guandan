package com.guandan.biz.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guandan.biz.entity.*;
import com.guandan.biz.service.*;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.core.PageResult;
import com.guandan.common.core.R;
import com.guandan.framework.auth.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/** H5/小程序：推广中心（合并原邀请有礼）、渠道码、访问追踪、代理申请与工作台 */
@RestController
@RequestMapping("/api/app/promo")
@RequiredArgsConstructor
public class AppPromoController {
    private final PromoBizService promoBizService;
    private final GdPromoRelationService relationService;
    private final GdPromoRewardService rewardService;
    private final GdPromoChannelService channelService;
    private final GdAgentService agentService;
    private final GdAgentApplyService applyService;
    private final GdMemberService memberService;
    private final NameHelper nameHelper;

    @Data
    public static class VisitBody {
        private String promoCode;
        private String channelCode;
        private String visitorKey;
        private String eventType;
        private String scene;
        private Long targetId;
    }

    @Data
    public static class ChannelBody {
        private String name;
        private String scene;
        private Long targetId;
    }

    @Anonymous
    @PostMapping("/visit")
    public R<Void> visit(@RequestBody VisitBody b, HttpServletRequest req) {
        String ip = req.getHeader("X-Forwarded-For");
        if (ip != null && !ip.isBlank()) ip = ip.split(",")[0].trim();
        else ip = req.getRemoteAddr();
        promoBizService.recordVisit(b.getPromoCode(), b.getChannelCode(), b.getVisitorKey(), b.getEventType(), ip, b.getScene(), b.getTargetId());
        return R.ok();
    }

    @GetMapping("/center")
    public R<Map<String, Object>> center() {
        return R.ok(promoBizService.memberCenter(SecurityUtils.userId()));
    }

    @GetMapping("/team")
    public R<PageResult<GdPromoRelation>> team(@RequestParam(defaultValue = "1") long pageNum, @RequestParam(defaultValue = "15") long pageSize) {
        Long uid = SecurityUtils.userId();
        Page<GdPromoRelation> p = relationService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdPromoRelation>()
                .eq(GdPromoRelation::getPromoterId, uid).orderByDesc(GdPromoRelation::getBindTime));
        if (!p.getRecords().isEmpty()) {
            Map<Long, GdMember> mm = memberService.listByIds(p.getRecords().stream().map(GdPromoRelation::getMemberId).toList())
                    .stream().collect(Collectors.toMap(GdMember::getId, x -> x));
            for (GdPromoRelation r : p.getRecords()) {
                GdMember m = mm.get(r.getMemberId());
                if (m != null) {
                    r.setMemberName(m.getNickname());
                    r.setMaskedPhone(PrivacyService.maskPhone(m.getPhone()));
                }
            }
        }
        return R.ok(PageResult.of(p));
    }

    @GetMapping("/rewards")
    public R<PageResult<GdPromoReward>> rewards(@RequestParam(required = false) Integer status,
                                                @RequestParam(defaultValue = "1") long pageNum,
                                                @RequestParam(defaultValue = "15") long pageSize) {
        Page<GdPromoReward> p = rewardService.page(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<GdPromoReward>()
                .eq(GdPromoReward::getBeneficiaryId, SecurityUtils.userId())
                .eq(status != null, GdPromoReward::getStatus, status)
                .orderByDesc(GdPromoReward::getId));
        nameHelper.members(p.getRecords(), GdPromoReward::getSourceMemberId, GdPromoReward::setSourceName);
        return R.ok(PageResult.of(p));
    }

    @GetMapping("/channels")
    public R<List<GdPromoChannel>> channels() {
        return R.ok(channelService.list(new LambdaQueryWrapper<GdPromoChannel>()
                .eq(GdPromoChannel::getOwnerMemberId, SecurityUtils.userId()).orderByDesc(GdPromoChannel::getId)));
    }

    @PostMapping("/channels")
    public R<GdPromoChannel> createChannel(@RequestBody ChannelBody b) {
        return R.ok("渠道已创建", promoBizService.createChannel(SecurityUtils.userId(), b.getName(), b.getScene(), b.getTargetId()));
    }

    @DeleteMapping("/channels/{id}")
    public R<Void> removeChannel(@PathVariable Long id) {
        channelService.remove(new LambdaQueryWrapper<GdPromoChannel>().eq(GdPromoChannel::getId, id).eq(GdPromoChannel::getOwnerMemberId, SecurityUtils.userId()));
        return R.okMsg("已删除");
    }

    @Anonymous
    @GetMapping("/agent/l1-cities")
    public R<List<Map<String, Object>>> l1Cities() {
        List<GdAgent> list = agentService.list(new LambdaQueryWrapper<GdAgent>().eq(GdAgent::getLevel, 1).eq(GdAgent::getStatus, 0).orderByAsc(GdAgent::getCity));
        Map<Long, GdMember> mm = list.isEmpty() ? Map.of() : memberService.listByIds(list.stream().map(GdAgent::getMemberId).toList())
                .stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        return R.ok(list.stream().map(a -> {
            GdMember m = mm.get(a.getMemberId());
            return Map.<String, Object>of("id", a.getId(), "city", a.getCity(), "name", m == null ? ("#" + a.getMemberId()) : m.getNickname());
        }).toList());
    }

    @PostMapping("/agent/apply")
    public R<GdAgentApply> applyAgent(@RequestBody GdAgentApply in) {
        return R.ok("申请已提交，请耐心等待审核", promoBizService.applyAgent(SecurityUtils.userId(), in));
    }

    @GetMapping("/agent/applies")
    public R<List<GdAgentApply>> myApplies() {
        return R.ok(applyService.list(new LambdaQueryWrapper<GdAgentApply>()
                .eq(GdAgentApply::getMemberId, SecurityUtils.userId()).orderByDesc(GdAgentApply::getId)));
    }

    @GetMapping("/agent/dashboard")
    public R<Map<String, Object>> dashboard() {
        return R.ok(promoBizService.agentDashboard(SecurityUtils.userId()));
    }

    @PostMapping("/agent/l2-review/{id}")
    public R<Void> l2Review(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        boolean approve = !Boolean.FALSE.equals(body.get("approve"));
        String remark = body.get("remark") == null ? "" : String.valueOf(body.get("remark"));
        promoBizService.l1ReviewApply(SecurityUtils.userId(), id, approve, remark);
        return R.okMsg(approve ? "已同意，提交平台终审" : "已拒绝申请");
    }

    @PostMapping("/agent/l2-toggle/{id}")
    public R<Void> l2Toggle(@PathVariable Long id, @RequestParam boolean enable) {
        promoBizService.toggleL2ByL1(SecurityUtils.userId(), id, enable);
        return R.okMsg(enable ? "已启用该二级代理" : "已停用该二级代理");
    }
}
