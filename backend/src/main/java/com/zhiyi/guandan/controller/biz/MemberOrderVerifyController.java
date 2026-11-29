package com.zhiyi.guandan.controller.biz;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.biz.GdBase;
import com.zhiyi.guandan.entity.biz.GdMemberBaseQuota;
import com.zhiyi.guandan.entity.biz.GdMemberOrder;
import com.zhiyi.guandan.entity.biz.GdVerifyRecord;
import com.zhiyi.guandan.entity.sys.SysUser;
import com.zhiyi.guandan.mapper.*;
import com.zhiyi.guandan.service.ComplianceService;
import com.zhiyi.guandan.util.ExcelUtil;
import com.zhiyi.guandan.util.SortHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/biz")
@RequiredArgsConstructor
public class MemberOrderVerifyController {
    private final GdMemberBaseQuotaMapper quotaMapper;
    private final GdMemberOrderMapper orderMapper;
    private final GdVerifyRecordMapper verifyMapper;
    private final GdBaseMapper baseMapper;
    private final SysUserMapper userMapper;
    private final ComplianceService complianceService;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // ==================== 会员按基地维度剩余次卡管理 ====================
    @GetMapping("/member-quotas")
    @RequirePerm("member:card:list")
    public R<PageResult<GdMemberBaseQuota>> listQuotas(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) String cardType,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdMemberBaseQuota> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("user_nickname", keyword).or().like("base_name", keyword));
        }
        if (baseId != null) qw.eq("base_id", baseId);
        if (cardType != null && !cardType.isBlank()) qw.eq("card_type", cardType);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "remainingTimes", "remaining_times", "usedTimes", "used_times",
                "totalTimes", "total_times", "createTime", "create_time"));
        return R.ok(PageResult.of(quotaMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PutMapping("/member-quotas/{id}")
    @RequirePerm("member:card:edit")
    @OperLog(module = "会员基地次卡", type = "调整余额", summary = "调整会员在指定基地的剩余免费次数")
    public R<GdMemberBaseQuota> updateQuota(@PathVariable Long id, @RequestBody GdMemberBaseQuota req) {
        GdMemberBaseQuota exist = quotaMapper.selectById(id);
        if (exist == null) throw new BusinessException("次卡记录不存在");
        exist.setTotalTimes(req.getTotalTimes());
        exist.setUsedTimes(req.getUsedTimes());
        exist.setRemainingTimes(req.getRemainingTimes());
        exist.setExpireTime(req.getExpireTime());
        exist.setUpdateTime(LocalDateTime.now());
        quotaMapper.updateById(exist);
        return R.ok("次卡余额更新成功", exist);
    }

    @GetMapping("/member-quotas/export")
    @RequirePerm("member:card:export")
    public void exportQuotas(HttpServletResponse response) throws IOException {
        List<GdMemberBaseQuota> list = quotaMapper.selectList(new QueryWrapper<GdMemberBaseQuota>().orderByDesc("create_time"));
        List<String> headers = List.of("ID", "会员昵称", "所属合作基地", "卡种", "总配额次数", "已核销次数", "剩余免费次数", "有效期至", "提交时间");
        List<List<Object>> rows = list.stream().map(q -> List.<Object>of(
                q.getId(), q.getUserNickname(), q.getBaseName(),
                "CARD_985".equals(q.getCardType()) ? "985畅打年卡" : "211竞技季卡",
                q.getTotalTimes(), q.getUsedTimes(), q.getRemainingTimes(),
                q.getExpireTime() != null ? q.getExpireTime().format(FMT) : "",
                q.getCreateTime() != null ? q.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "会员基地次卡余额表", "基地次卡余额", headers, rows);
    }

    // ==================== 会员充值订单 (211元卡 / 985元卡) ====================
    @GetMapping("/member-orders")
    @RequirePerm("member:order:list")
    public R<PageResult<GdMemberOrder>> listOrders(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String cardType,
            @RequestParam(required = false) Integer payStatus,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdMemberOrder> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("order_no", keyword).or().like("user_nickname", keyword));
        }
        if (cardType != null && !cardType.isBlank()) qw.eq("card_type", cardType);
        if (payStatus != null) qw.eq("pay_status", payStatus);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "amount", "amount", "payStatus", "pay_status", "createTime", "create_time"));
        return R.ok(PageResult.of(orderMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/member-orders/purchase")
    @Transactional(rollbackFor = Exception.class)
    @OperLog(module = "会员充值", type = "开卡充值", summary = "开通211/985会员卡并按基地维度自动派发免费体验次数")
    public R<GdMemberOrder> purchaseCard(@RequestBody PurchaseReq req) {
        Long uid = req.getUserId() != null ? req.getUserId() : UserContext.getUserId();
        SysUser user = userMapper.selectById(uid);
        if (user == null) throw new BusinessException("会员用户不存在");

        boolean is985 = "CARD_985".equalsIgnoreCase(req.getCardType());
        String cardType = is985 ? "CARD_985" : "CARD_211";
        int grantTimes = is985
                ? complianceService.getIntConfig("member.card985.base_times", 12)
                : complianceService.getIntConfig("member.card211.base_times", 5);
        int validDays = is985 ? 365 : 90;
        LocalDateTime expireAt = LocalDateTime.now().plusDays(validDays);

        GdMemberOrder order = new GdMemberOrder();
        order.setOrderNo("GD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", (int) (Math.random() * 900 + 100)));
        order.setUserId(user.getId());
        order.setUserNickname(user.getNickname());
        order.setCardType(cardType);
        order.setCardName(is985 ? "985元竞技畅打年卡" : "211元竞技季卡");
        order.setAmount(new BigDecimal(is985 ? "985.00" : "211.00"));
        order.setGrantTimesPerBase(grantTimes);
        order.setPayStatus(1);
        order.setPayChannel(req.getPayChannel() != null ? req.getPayChannel() : "WECHAT");
        order.setPayTime(LocalDateTime.now());
        order.setRemark(req.getRemark() != null ? req.getRemark() : "成功开通会员卡，所有在营合作基地已自动配发免费次数");
        order.setCreateTime(LocalDateTime.now());
        orderMapper.insert(order);

        user.setMemberCardType(cardType);
        user.setMemberExpireTime(expireAt);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        // 按基地维度累加剩余免费次数
        List<GdBase> activeBases = baseMapper.selectList(new LambdaQueryWrapper<GdBase>().eq(GdBase::getStatus, 1));
        for (GdBase b : activeBases) {
            GdMemberBaseQuota q = quotaMapper.selectOne(new LambdaQueryWrapper<GdMemberBaseQuota>()
                    .eq(GdMemberBaseQuota::getUserId, user.getId())
                    .eq(GdMemberBaseQuota::getBaseId, b.getId()));
            if (q == null) {
                q = new GdMemberBaseQuota();
                q.setUserId(user.getId());
                q.setUserNickname(user.getNickname());
                q.setBaseId(b.getId());
                q.setBaseName(b.getBaseName());
                q.setCardType(cardType);
                q.setTotalTimes(grantTimes);
                q.setUsedTimes(0);
                q.setRemainingTimes(grantTimes);
                q.setExpireTime(expireAt);
                q.setCreateTime(LocalDateTime.now());
                q.setUpdateTime(LocalDateTime.now());
                quotaMapper.insert(q);
            } else {
                q.setCardType(cardType);
                q.setTotalTimes(q.getTotalTimes() + grantTimes);
                q.setRemainingTimes(q.getRemainingTimes() + grantTimes);
                q.setExpireTime(expireAt);
                q.setUpdateTime(LocalDateTime.now());
                quotaMapper.updateById(q);
            }
        }
        return R.ok("开通" + order.getCardName() + "成功！各合作基地已增加 " + grantTimes + " 次免费核销权益", order);
    }

    @PutMapping("/member-orders/{id}")
    @RequirePerm("member:order:edit")
    @OperLog(module = "会员订单", type = "修改", summary = "编辑会员订单备注与状态")
    public R<GdMemberOrder> updateOrder(@PathVariable Long id, @RequestBody GdMemberOrder req) {
        GdMemberOrder exist = orderMapper.selectById(id);
        if (exist == null) throw new BusinessException("订单不存在");
        exist.setPayStatus(req.getPayStatus());
        exist.setRemark(req.getRemark());
        orderMapper.updateById(exist);
        return R.ok("更新成功", exist);
    }

    @DeleteMapping("/member-orders/{id}")
    @RequirePerm("member:order:delete")
    @OperLog(module = "会员订单", type = "删除", summary = "删除会员订单记录")
    public R<Void> deleteOrder(@PathVariable Long id) {
        orderMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/member-orders/export")
    @RequirePerm("member:order:export")
    public void exportOrders(HttpServletResponse response) throws IOException {
        List<GdMemberOrder> list = orderMapper.selectList(new QueryWrapper<GdMemberOrder>().orderByDesc("create_time"));
        List<String> headers = List.of("订单ID", "订单编号", "会员昵称", "会员卡名称", "金额(元)", "单基地配发次数", "渠道", "状态", "提交时间");
        List<List<Object>> rows = list.stream().map(o -> List.<Object>of(
                o.getId(), o.getOrderNo(), o.getUserNickname(), o.getCardName(),
                o.getAmount(), o.getGrantTimesPerBase(), o.getPayChannel(),
                o.getPayStatus() == 1 ? "已生效" : "待处理",
                o.getCreateTime() != null ? o.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "会员充值订单台账", "会员订单", headers, rows);
    }

    // ==================== 基地次卡核销记录 (基地老板扫码 / 后台扣次) ====================
    @GetMapping("/verify-records")
    @RequirePerm("member:verify:list")
    public R<PageResult<GdVerifyRecord>> listVerifies(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) String verifyType,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdVerifyRecord> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("user_nickname", keyword).or().like("base_name", keyword).or().like("verify_code", keyword));
        }
        if (baseId != null) qw.eq("base_id", baseId);
        if (verifyType != null && !verifyType.isBlank()) qw.eq("verify_type", verifyType);
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "verifyTimes", "verify_times", "verifyType", "verify_type", "createTime", "create_time"));
        return R.ok(PageResult.of(verifyMapper.selectPage(new Page<>(pageNum, pageSize), qw)));
    }

    @PostMapping("/verify-records/deduct")
    @RequirePerm("member:verify:scan")
    @Transactional(rollbackFor = Exception.class)
    @OperLog(module = "基地核销", type = "扣次核销", summary = "基地老板扫码或后台管理员扣减会员基地次卡")
    public R<GdVerifyRecord> deductVerify(@RequestBody VerifyReq req) {
        if (req.getUserId() == null || req.getBaseId() == null) {
            throw new BusinessException("请选择会员及核销的合作基地");
        }
        int times = req.getVerifyTimes() == null || req.getVerifyTimes() < 1 ? 1 : req.getVerifyTimes();
        GdMemberBaseQuota quota = quotaMapper.selectOne(new LambdaQueryWrapper<GdMemberBaseQuota>()
                .eq(GdMemberBaseQuota::getUserId, req.getUserId())
                .eq(GdMemberBaseQuota::getBaseId, req.getBaseId()));
        if (quota == null || quota.getRemainingTimes() < times) {
            throw new BusinessException("该会员在此基地的剩余免费次数不足，请先开通211/985会员卡或更换基地");
        }

        int before = quota.getRemainingTimes();
        int after = before - times;
        quota.setUsedTimes(quota.getUsedTimes() + times);
        quota.setRemainingTimes(after);
        quota.setUpdateTime(LocalDateTime.now());
        quotaMapper.updateById(quota);

        GdVerifyRecord vr = new GdVerifyRecord();
        vr.setVerifyCode(req.getVerifyCode() != null && !req.getVerifyCode().isBlank()
                ? req.getVerifyCode()
                : "HX-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        vr.setUserId(quota.getUserId());
        vr.setUserNickname(quota.getUserNickname());
        vr.setBaseId(quota.getBaseId());
        vr.setBaseName(quota.getBaseName());
        vr.setVerifyTimes(times);
        vr.setBeforeRemaining(before);
        vr.setAfterRemaining(after);
        vr.setVerifyType(req.getVerifyType() != null ? req.getVerifyType() : "SCAN");
        vr.setOperatorName(UserContext.getNickname());
        vr.setRemark(req.getRemark() != null ? req.getRemark() : ("SCAN".equals(vr.getVerifyType()) ? "基地老板现场扫码核销" : "管理员后台扣次核销"));
        vr.setCreateTime(LocalDateTime.now());
        verifyMapper.insert(vr);
        return R.ok("核销成功！该基地剩余免费次数：" + after + " 次", vr);
    }

    @DeleteMapping("/verify-records/{id}")
    @RequirePerm("member:verify:delete")
    @OperLog(module = "基地核销", type = "删除", summary = "删除核销记录")
    public R<Void> deleteVerify(@PathVariable Long id) {
        verifyMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/verify-records/export")
    @RequirePerm("member:verify:export")
    public void exportVerifies(HttpServletResponse response) throws IOException {
        List<GdVerifyRecord> list = verifyMapper.selectList(new QueryWrapper<GdVerifyRecord>().orderByDesc("create_time"));
        List<String> headers = List.of("核销ID", "核销码", "会员昵称", "核销基地", "扣减次数", "核销前剩余", "核销后剩余", "核销方式", "操作人", "核销时间");
        List<List<Object>> rows = list.stream().map(v -> List.<Object>of(
                v.getId(), v.getVerifyCode(), v.getUserNickname(), v.getBaseName(),
                v.getVerifyTimes(), v.getBeforeRemaining(), v.getAfterRemaining(),
                "SCAN".equals(v.getVerifyType()) ? "基地扫码核销" : "后台手动扣次",
                v.getOperatorName(), v.getCreateTime() != null ? v.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "基地次卡核销台账", "核销记录", headers, rows);
    }

    @Data
    public static class PurchaseReq {
        private Long userId;
        private String cardType;
        private String payChannel;
        private String remark;
    }

    @Data
    public static class VerifyReq {
        private Long userId;
        private Long baseId;
        private Integer verifyTimes;
        private String verifyType;
        private String verifyCode;
        private String remark;
    }
}
