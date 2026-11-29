package com.zhiyi.guandan.controller.biz;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.biz.GdBanner;
import com.zhiyi.guandan.entity.biz.GdCoupon;
import com.zhiyi.guandan.entity.biz.GdInviteRecord;
import com.zhiyi.guandan.entity.sys.SysUser;
import com.zhiyi.guandan.mapper.GdBannerMapper;
import com.zhiyi.guandan.mapper.GdCouponMapper;
import com.zhiyi.guandan.mapper.GdInviteRecordMapper;
import com.zhiyi.guandan.mapper.SysUserMapper;
import com.zhiyi.guandan.util.ExcelUtil;
import com.zhiyi.guandan.util.SortHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/biz")
@RequiredArgsConstructor
public class MarketingController {
    private final GdBannerMapper bannerMapper;
    private final GdCouponMapper couponMapper;
    private final GdInviteRecordMapper inviteMapper;
    private final SysUserMapper userMapper;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ==================== 首页轮播图管理 ====================
    @GetMapping("/banners")
    @RequirePerm("marketing:banner:list")
    public R<PageResult<GdBanner>> listBanners(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdBanner> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) qw.like("title", keyword);
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "sortOrder", "sort_order", "status", "status", "createTime", "create_time"));
        return R.ok(PageResult.of(bannerMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/banners")
    @RequirePerm("marketing:banner:add")
    @OperLog(module = "轮播图管理", type = "新增", summary = "新增首页官方赛事/课程轮播图")
    public R<GdBanner> addBanner(@RequestBody GdBanner b) {
        if (b.getStatus() == null) b.setStatus(1);
        if (b.getSortOrder() == null) b.setSortOrder(1);
        if (b.getImageUrl() == null || b.getImageUrl().isBlank()) b.setImageUrl("/images/banner-1.svg");
        b.setCreateTime(LocalDateTime.now());
        bannerMapper.insert(b);
        return R.ok("新增轮播成功", b);
    }

    @PutMapping("/banners/{id}")
    @RequirePerm("marketing:banner:edit")
    @OperLog(module = "轮播图管理", type = "修改", summary = "编辑轮播图配置")
    public R<GdBanner> updateBanner(@PathVariable Long id, @RequestBody GdBanner b) {
        b.setId(id);
        bannerMapper.updateById(b);
        return R.ok("更新成功", b);
    }

    @DeleteMapping("/banners/{id}")
    @RequirePerm("marketing:banner:delete")
    @OperLog(module = "轮播图管理", type = "删除", summary = "删除轮播图")
    public R<Void> deleteBanner(@PathVariable Long id) {
        bannerMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    // ==================== 优惠券 / 免费体验券管理 ====================
    @GetMapping("/coupons")
    @RequirePerm("marketing:coupon:list")
    public R<PageResult<GdCoupon>> listCoupons(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String couponType,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdCoupon> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("coupon_code", keyword).or().like("user_nickname", keyword).or().like("coupon_name", keyword));
        }
        if (status != null) qw.eq("status", status);
        if (couponType != null && !couponType.isBlank()) qw.eq("coupon_type", couponType);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "status", "status", "expireTime", "expire_time", "createTime", "create_time"));
        return R.ok(PageResult.of(couponMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/coupons")
    @RequirePerm("marketing:coupon:add")
    @OperLog(module = "优惠券管理", type = "发券", summary = "向指定选手发放基地免费体验券")
    public R<GdCoupon> issueCoupon(@RequestBody GdCoupon c) {
        if (c.getUserId() == null) throw new BusinessException("请选择获券选手");
        SysUser u = userMapper.selectById(c.getUserId());
        if (u == null) throw new BusinessException("用户不存在");
        c.setUserNickname(u.getNickname());
        c.setCouponCode("FREE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        if (c.getCouponName() == null || c.getCouponName().isBlank()) c.setCouponName("官方竞技基地免费体验券");
        if (c.getCouponType() == null || c.getCouponType().isBlank()) c.setCouponType("ACTIVITY");
        if (c.getApplicableBase() == null || c.getApplicableBase().isBlank()) c.setApplicableBase("全国官方合作基地通用");
        if (c.getExpireTime() == null) c.setExpireTime(LocalDateTime.now().plusDays(30));
        c.setStatus(0);
        c.setCreateTime(LocalDateTime.now());
        couponMapper.insert(c);
        return R.ok("免费体验券发放成功", c);
    }

    @PutMapping("/coupons/{id}")
    @RequirePerm("marketing:coupon:edit")
    @OperLog(module = "优惠券管理", type = "修改", summary = "更新优惠券核销状态")
    public R<GdCoupon> updateCoupon(@PathVariable Long id, @RequestBody GdCoupon c) {
        c.setId(id);
        if (Integer.valueOf(1).equals(c.getStatus()) && c.getUsedTime() == null) {
            c.setUsedTime(LocalDateTime.now());
        }
        couponMapper.updateById(c);
        return R.ok("更新成功", c);
    }

    @DeleteMapping("/coupons/{id}")
    @RequirePerm("marketing:coupon:delete")
    @OperLog(module = "优惠券管理", type = "删除", summary = "删除优惠券记录")
    public R<Void> deleteCoupon(@PathVariable Long id) {
        couponMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/coupons/export")
    @RequirePerm("marketing:coupon:export")
    public void exportCoupons(HttpServletResponse response) throws IOException {
        List<GdCoupon> list = couponMapper.selectList(new QueryWrapper<GdCoupon>().orderByDesc("create_time"));
        List<String> headers = List.of("券ID", "券码", "券名称", "持有人", "适用基地", "状态", "过期时间", "来源", "发放时间");
        List<List<Object>> rows = list.stream().map(c -> List.<Object>of(
                c.getId(), c.getCouponCode(), c.getCouponName(), c.getUserNickname(),
                Objects.toString(c.getApplicableBase(), ""),
                c.getStatus() == 0 ? "未使用" : (c.getStatus() == 1 ? "已核销" : "已过期"),
                c.getExpireTime() != null ? c.getExpireTime().format(FMT) : "",
                Objects.toString(c.getSourceDesc(), ""),
                c.getCreateTime() != null ? c.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "免费体验券发放台账", "优惠券", headers, rows);
    }

    // ==================== 邀请裂变数据 ====================
    @GetMapping("/invites")
    @RequirePerm("marketing:invite:list")
    public R<PageResult<GdInviteRecord>> listInvites(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer rewardStatus,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdInviteRecord> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("inviter_name", keyword).or().like("invitee_name", keyword).or().like("invite_code", keyword));
        }
        if (rewardStatus != null) qw.eq("reward_status", rewardStatus);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "rewardStatus", "reward_status", "createTime", "create_time"));
        return R.ok(PageResult.of(inviteMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @DeleteMapping("/invites/{id}")
    @RequirePerm("marketing:invite:delete")
    @OperLog(module = "邀请裂变", type = "删除", summary = "删除邀请裂变记录")
    public R<Void> deleteInvite(@PathVariable Long id) {
        inviteMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/invites/export")
    @RequirePerm("marketing:invite:export")
    public void exportInvites(HttpServletResponse response) throws IOException {
        List<GdInviteRecord> list = inviteMapper.selectList(new QueryWrapper<GdInviteRecord>().orderByDesc("create_time"));
        List<String> headers = List.of("ID", "邀请人", "被邀请好友", "邀请码", "双方赠券状态", "邀请人券码", "好友券码", "成功时间");
        List<List<Object>> rows = list.stream().map(i -> List.<Object>of(
                i.getId(), i.getInviterName(), i.getInviteeName(), i.getInviteCode(),
                Integer.valueOf(1).equals(i.getRewardStatus()) ? "双方已获免费券" : "待发放",
                Objects.toString(i.getInviterCouponCode(), ""), Objects.toString(i.getInviteeCouponCode(), ""),
                i.getCreateTime() != null ? i.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "邀请裂变数据报表", "邀请裂变", headers, rows);
    }
}
