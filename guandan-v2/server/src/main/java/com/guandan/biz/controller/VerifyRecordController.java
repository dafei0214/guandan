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
import com.guandan.biz.app.AppMineController;
import com.guandan.common.utils.RedisCache;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

/** 核销记录 */
@RestController
@RequestMapping("/api/admin/gd/verifyRecord")
@RequiredArgsConstructor
public class VerifyRecordController extends BaseCrudController<GdVerifyRecordService, GdVerifyRecord> {
    @Override public String permPrefix() { return "gd:verifyRecord"; }
    @Override public String moduleName() { return "核销记录"; }
    private final NameHelper nameHelper;
    private final GdMemberCardService cardService;
    private final GdMemberCouponService couponService;
    private final GdMemberService memberService;
    private final GdBaseService baseService;
    private final CardBizService cardBizService;
    private final RedisCache redisCache;
    private final BookingService bookingService;

    @Override protected String scopeColumn() { return "base_id"; }

    @Data
    public static class ScanBody { private String code; private Long baseId; private Long memberCardId; private Long couponId; private Integer times; private Long bookingId; private String remark; }

    /** 基地馆长只能核销本基地；管理员需选择核销基地 */
    private Long resolveBase(Long baseId) {
        Long scope = SecurityUtils.scopeBaseId();
        if (scope != null) return scope;
        if (baseId == null) throw new BizException("请选择核销基地");
        return baseId;
    }

    private Long memberByCode(String code) {
        if (code == null || code.isBlank()) throw new BizException("请输入会员核销码");
        String mid = redisCache.getStr(AppMineController.VERIFY_KEY + code.replace("GDVERIFY:", "").trim());
        if (mid == null) throw new BizException("核销码无效或已过期，请让会员在“我的 → 核销码”刷新");
        return Long.valueOf(mid);
    }

    /** 扫码/输入核销码：查询会员在该基地可用的会员卡与免费券 */
    @PostMapping("/lookup")
    @Perm("@:scan")
    public R<Map<String, Object>> lookup(@RequestBody ScanBody b) {
        Long baseId = resolveBase(b.getBaseId());
        Long mid = memberByCode(b.getCode());
        GdMember m = memberService.getById(mid);
        GdBase base = baseService.getById(baseId);
        Map<String, Object> r = new HashMap<>();
        r.put("member", Map.of("id", m.getId(), "nickname", m.getNickname(), "phone", m.getPhone().replaceAll("(\\d{3})\\d{4}(\\d{4})", "$1****$2")));
        r.put("baseName", base == null ? "" : base.getName());
        r.put("cards", cardService.list(new LambdaQueryWrapper<GdMemberCard>().eq(GdMemberCard::getMemberId, mid).eq(GdMemberCard::getBaseId, baseId)
                .eq(GdMemberCard::getStatus, 0).gt(GdMemberCard::getRemainTimes, 0).gt(GdMemberCard::getExpireTime, LocalDateTime.now())));
        r.put("coupons", couponService.list(new LambdaQueryWrapper<GdMemberCoupon>().eq(GdMemberCoupon::getMemberId, mid).eq(GdMemberCoupon::getStatus, 0)
                .gt(GdMemberCoupon::getExpireTime, LocalDateTime.now()).and(w -> w.isNull(GdMemberCoupon::getBaseId).or().eq(GdMemberCoupon::getBaseId, baseId))));
        r.put("bookings", bookingService.todayOf(mid, baseId));
        return R.ok(r);
    }

    /** 扫码核销：扣减会员卡次数或使用免费券，核销码随即作废 */
    @PostMapping("/scan")
    @Perm("@:scan")
    @Log(title = "扫码核销", type = Log.BizType.UPDATE)
    @Transactional(rollbackFor = Exception.class)
    public R<Void> scan(@RequestBody ScanBody b) {
        Long baseId = resolveBase(b.getBaseId());
        Long mid = memberByCode(b.getCode());
        String op = SecurityUtils.get().getNickname() + "（后台）";
        String remark = b.getRemark() == null || b.getRemark().isBlank() ? "扫码核销" : b.getRemark();
        GdVerifyRecord rec = null;
        if (b.getMemberCardId() != null) {
            GdMemberCard c = cardService.getById(b.getMemberCardId());
            if (c == null || !c.getMemberId().equals(mid)) throw new BizException("会员卡与核销码不匹配");
            rec = cardBizService.verifyCard(c.getId(), b.getTimes() == null ? 1 : b.getTimes(), CardBizService.WAY_SCAN, baseId, op, remark);
        } else if (b.getCouponId() != null) {
            GdMemberCoupon c = couponService.getById(b.getCouponId());
            if (c == null || !c.getMemberId().equals(mid)) throw new BizException("优惠券与核销码不匹配");
            rec = cardBizService.verifyCoupon(c.getId(), baseId, CardBizService.WAY_SCAN, op, remark);
        } else if (b.getBookingId() == null) throw new BizException("请选择要核销的会员卡或免费券");
        redisCache.delete(AppMineController.VERIFY_KEY + b.getCode().replace("GDVERIFY:", "").trim());
        if (b.getBookingId() != null) bookingService.checkIn(b.getBookingId(), mid, baseId, rec == null ? null : rec.getId(), op);
        return R.okMsg(b.getBookingId() == null ? "核销成功" : rec == null ? "已完成到店签到" : "核销成功，已完成到店签到");
    }

    /** 撤销核销：退回次数 / 恢复免费券 */
    @PutMapping("/revoke/{id}")
    @Perm("@:revoke")
    @Log(title = "撤销核销", type = Log.BizType.UPDATE)
    public R<Void> revoke(@PathVariable Long id, @RequestParam(required = false) String reason) {
        checkScope(service.getById(id));
        cardBizService.revoke(id, reason, SecurityUtils.get().getNickname());
        return R.okMsg("已撤销，次数/免费券已退回会员");
    }

    @Override
    protected void fill(List<GdVerifyRecord> list) {
        nameHelper.members(list, GdVerifyRecord::getMemberId, GdVerifyRecord::setMemberName);
        nameHelper.bases(list, GdVerifyRecord::getBaseId, GdVerifyRecord::setBaseName);
        Set<Long> cids = new HashSet<>(), qids = new HashSet<>();
        list.forEach(x -> { if (x.getMemberCardId() != null) cids.add(x.getMemberCardId()); if (x.getCouponId() != null) qids.add(x.getCouponId()); });
        Map<Long, String> cn = new HashMap<>(), qn = new HashMap<>();
        if (!cids.isEmpty()) cardService.listByIds(cids).forEach(c -> cn.put(c.getId(), c.getCardName() + "(" + c.getCardNo() + ")"));
        if (!qids.isEmpty()) couponService.listByIds(qids).forEach(c -> qn.put(c.getId(), c.getCouponName()));
        list.forEach(x -> x.setItemName(x.getMemberCardId() != null ? cn.get(x.getMemberCardId()) : qn.get(x.getCouponId())));
    }

    @Override
    protected void beforeSave(GdVerifyRecord r, boolean isAdd) { throw new BizException("核销记录由核销操作自动生成，不支持手工新增或修改"); }
}
