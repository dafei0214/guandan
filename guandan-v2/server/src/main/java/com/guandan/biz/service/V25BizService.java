package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.*;
import com.guandan.biz.mapper.*;
import com.guandan.common.exception.BizException;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * v2.5 增量业务引擎：
 * 1. 赛事颁奖与电子证书生成
 * 2. 赛事报名合规模拟支付、优惠券叠加组规则引擎、超时关单、退款审核
 * 3. 俱乐部/门店组织入驻审核与成员管理
 * 4. 商家引流商品下单、核销码核销与退款
 * 5. 选手成长档案与年度战报汇总
 * 6. 集赞解锁优惠券任务与好友助力
 */
@Service
@RequiredArgsConstructor
public class V25BizService {
    private final GdAwardMapper awardMapper;
    private final GdEventMapper eventMapper;
    private final GdEventScoreMapper scoreMapper;
    private final GdEventSignupMapper signupMapper;
    private final GdPaymentOrderMapper payOrderMapper;
    private final GdMemberCouponMapper couponMapper;
    private final GdCouponTemplateMapper templateMapper;
    private final GdOrgMapper orgMapper;
    private final GdOrgMemberMapper orgMemberMapper;
    private final GdBaseMapper baseMapper;
    private final GdMerchantItemMapper itemMapper;
    private final GdMerchantOrderMapper merchantOrderMapper;
    private final GdGrowthEventMapper growthMapper;
    private final GdInstructorMapper instructorMapper;
    private final GdCourseMapper courseMapper;
    private final GdCourseSignupMapper courseSignupMapper;
    private final GdMemberMapper memberMapper;
    private final GdPointLogMapper pointLogMapper;
    private final GdCouponLikeMapper likeMapper;
    private final CouponBizService couponBizService;
    private final NotifyService notifyService;
    private final ConfigService configService;
    private final BeanService beanService;

    // ==================== 1. 赛事颁奖与电子证书 ====================
    @Transactional(rollbackFor = Exception.class)
    public int autoGenerateAwards(Long eventId, String operator) {
        GdEvent ev = eventMapper.selectById(eventId);
        if (ev == null) throw new BizException("赛事不存在");
        List<GdEventScore> scores = scoreMapper.selectList(new LambdaQueryWrapper<GdEventScore>()
                .eq(GdEventScore::getEventId, eventId).orderByAsc(GdEventScore::getRanking).orderByDesc(GdEventScore::getPoints));
        if (scores.isEmpty()) throw new BizException("该赛事尚未产生最终成绩，请先在“编排计分”结束赛事或录入成绩");
        int created = 0;
        String day = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        for (GdEventScore s : scores) {
            if (s.getRanking() == null || s.getRanking() > 8) continue;
            long exists = awardMapper.selectCount(new LambdaQueryWrapper<GdAward>()
                    .eq(GdAward::getEventId, eventId).eq(GdAward::getMemberId, s.getMemberId()));
            if (exists > 0) continue;
            GdAward a = new GdAward();
            a.setEventId(eventId);
            a.setMemberId(s.getMemberId());
            a.setRanking(s.getRanking());
            a.setPointsAwarded(s.getPoints() == null ? 0 : s.getPoints());
            a.setAwardTitle(switch (s.getRanking()) {
                case 1 -> "冠军 🏆";
                case 2 -> "亚军 🥈";
                case 3 -> "季军 🥉";
                case 4 -> "殿军 · 优胜奖";
                default -> "前八强 · 竞技风尚奖";
            });
            a.setCertNo("CERT-" + day + "-" + String.format("%04d", new Random().nextInt(9000) + 1000));
            a.setIssueTime(LocalDateTime.now());
            a.setRemark("依据【" + ev.getName() + "】正式成绩自动颁发（操作人：" + operator + "）");
            awardMapper.insert(a);

            // 同步写入选手成长档案里程碑
            GdMember gm = memberMapper.selectById(s.getMemberId());
            GdGrowthEvent ge = new GdGrowthEvent();
            ge.setMemberId(s.getMemberId());
            ge.setEventType(2);
            ge.setTitle("荣获【" + ev.getName() + "】" + a.getAwardTitle());
            ge.setSubtitle("电子证书编号 " + a.getCertNo() + " · 积分 +" + a.getPointsAwarded());
            ge.setRankLevel(gm == null ? 1 : gm.getRankLevel());
            ge.setPointsSnapshot(gm == null ? 0 : gm.getPoints());
            ge.setBizId(eventId);
            ge.setHappenTime(LocalDateTime.now());
            growthMapper.insert(ge);

            notifyService.send(s.getMemberId(), NotifyService.TYPE_EVENT, "获得电子荣誉证书",
                    "恭喜在【" + ev.getName() + "】荣获 " + a.getAwardTitle() + "！证书编号：" + a.getCertNo() + "，可在赛事详情生成分享海报。", eventId, false);
            created++;
        }
        return created;
    }

    // ==================== 2. 赛事报名合规模拟支付 & 叠加券引擎 & 退款 ====================
    /** 计算所选优惠券叠加抵扣额（同 stack_group 互斥，不同组可叠加） */
    public BigDecimal calcCouponDiscount(Long memberId, List<Long> couponIds, BigDecimal feeAmount) {
        if (couponIds == null || couponIds.isEmpty() || feeAmount == null || feeAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }
        Set<String> usedGroups = new HashSet<>();
        BigDecimal total = BigDecimal.ZERO;
        LocalDateTime now = LocalDateTime.now();
        for (Long cid : new LinkedHashSet<>(couponIds)) {
            GdMemberCoupon mc = couponMapper.selectById(cid);
            if (mc == null || !memberId.equals(mc.getMemberId()) || !Integer.valueOf(0).equals(mc.getStatus()))
                throw new BizException("所选优惠券不可用或已被使用");
            if (mc.getExpireTime() != null && mc.getExpireTime().isBefore(now))
                throw new BizException("优惠券【" + mc.getCouponName() + "】已过期");
            GdCouponTemplate tpl = templateMapper.selectById(mc.getTemplateId());
            String group = (tpl != null && tpl.getStackGroup() != null && !tpl.getStackGroup().isBlank()) ? tpl.getStackGroup() : "DEFAULT";
            if (!usedGroups.add(group)) {
                throw new BizException("优惠券叠加规则校验失败：同组（" + group + "）优惠券不可重复叠加，请选择不同叠加组的券");
            }
            BigDecimal disc = (tpl != null && tpl.getDiscountAmount() != null) ? tpl.getDiscountAmount() : BigDecimal.ZERO;
            if (disc.compareTo(BigDecimal.ZERO) <= 0) disc = new BigDecimal("10.00");
            total = total.add(disc);
        }
        return total.min(feeAmount);
    }

    /** 创建收费赛事报名支付单（模拟微信支付闭环） */
    @Transactional(rollbackFor = Exception.class)
    public GdPaymentOrder createEventPayOrder(Long eventId, Long memberId, String teamName, String phone, Long partnerId, List<Long> couponIds) {
        GdEvent e = eventMapper.selectById(eventId);
        if (e == null || e.getStatus() != 0) throw new BizException("赛事当前不可报名");
        long dup = signupMapper.selectCount(new LambdaQueryWrapper<GdEventSignup>()
                .eq(GdEventSignup::getEventId, eventId).eq(GdEventSignup::getMemberId, memberId).eq(GdEventSignup::getStatus, 0));
        if (dup > 0) throw new BizException("您已报名该赛事");

        BigDecimal fee = e.getFeeAmount() == null ? BigDecimal.ZERO : e.getFeeAmount();
        if (fee.compareTo(BigDecimal.ZERO) <= 0) throw new BizException("该赛事为免费赛事，请直接报名");

        BigDecimal discount = calcCouponDiscount(memberId, couponIds, fee);
        BigDecimal payAmount = fee.subtract(discount).max(BigDecimal.ZERO);

        boolean ok = eventMapper.update(null, new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, eventId)
                .apply("signup_count < max_players").setSql("signup_count = signup_count + 1")) > 0;
        if (!ok) throw new BizException("赛事名额已满");

        String orderNo = "PAY" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", new Random().nextInt(900) + 100);
        int expireMin = (int) configService.getLong("gd.event.payExpireMinutes", 15);

        GdMember me = memberMapper.selectById(memberId);
        GdEventSignup su = new GdEventSignup();
        su.setEventId(eventId);
        su.setMemberId(memberId);
        su.setTeamName(teamName);
        su.setPhone(phone != null && !phone.isBlank() ? phone : (me != null ? me.getPhone() : null));
        su.setPartnerId(partnerId);
        su.setPartnerStatus(partnerId == null ? 0 : 1);
        su.setStatus(0);
        su.setPayStatus(payAmount.compareTo(BigDecimal.ZERO) == 0 ? 1 : 0);
        su.setPaymentOrderNo(orderNo);
        signupMapper.insert(su);

        GdPaymentOrder ord = new GdPaymentOrder();
        ord.setOrderNo(orderNo);
        ord.setBizType(1);
        ord.setBizId(eventId);
        ord.setBizTitle(e.getName() + " 报名服务费");
        ord.setMemberId(memberId);
        ord.setFeeAmount(fee);
        ord.setDiscountAmount(discount);
        ord.setPayAmount(payAmount);
        ord.setCouponIds(couponIds == null || couponIds.isEmpty() ? null : couponIds.stream().map(String::valueOf).collect(Collectors.joining(",")));
        ord.setPayStatus(0);
        ord.setPayChannel(1);
        ord.setExpireTime(LocalDateTime.now().plusMinutes(expireMin));
        ord.setRemark(discount.compareTo(BigDecimal.ZERO) > 0 ? "优惠券叠加抵扣 ¥" + discount : "赛事报名服务费");
        payOrderMapper.insert(ord);

        // 若优惠券全额抵扣直接幂等完成支付
        if (payAmount.compareTo(BigDecimal.ZERO) == 0) {
            return mockPayOrder(orderNo, memberId, false);
        }
        return ord;
    }

    /** 幂等模拟支付确认（transaction_id 唯一防重） */
    @Transactional(rollbackFor = Exception.class)
    public GdPaymentOrder mockPayOrder(String orderNo, Long operatorMemberId, boolean isAdmin) {
        GdPaymentOrder ord = payOrderMapper.selectOne(new LambdaQueryWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, orderNo));
        if (ord == null) throw new BizException("支付订单不存在");
        if (!isAdmin && operatorMemberId != null && !ord.getMemberId().equals(operatorMemberId))
            throw new BizException(403, "无权操作他人订单");
        if (ord.getPayStatus() == 1) return ord; // 幂等返回
        if (ord.getPayStatus() != 0) throw new BizException("订单状态不可支付（已关闭或已退款）");

        // 核销抵扣券
        if (ord.getCouponIds() != null && !ord.getCouponIds().isBlank()) {
            for (String s : ord.getCouponIds().split(",")) {
                Long cid = Long.valueOf(s.trim());
                int updated = couponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>()
                        .eq(GdMemberCoupon::getId, cid).eq(GdMemberCoupon::getStatus, 0)
                        .set(GdMemberCoupon::getStatus, 1).set(GdMemberCoupon::getUseTime, LocalDateTime.now()));
                if (updated == 0) throw new BizException("所选优惠券已被使用，请重新下单");
            }
        }
        ord.setPayStatus(1);
        ord.setPayChannel(isAdmin ? 2 : 1);
        ord.setTransactionId((isAdmin ? "ADM_" : "SIM_WX_") + orderNo);
        ord.setPayTime(LocalDateTime.now());
        payOrderMapper.updateById(ord);

        if (ord.getBizType() == 1) {
            signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                    .eq(GdEventSignup::getPaymentOrderNo, orderNo).set(GdEventSignup::getPayStatus, 1));
            beanService.complete(ord.getMemberId(), "EVENT", ord.getBizId(), ord.getBizTitle());
            notifyService.send(ord.getMemberId(), NotifyService.TYPE_EVENT, "赛事报名缴费成功",
                    "【" + ord.getBizTitle() + "】实付 ¥" + ord.getPayAmount() + "（合规模拟支付），报名已正式生效。", ord.getBizId(), false);
        }
        return ord;
    }

    /** 会员赛前申请退款 */
    @Transactional(rollbackFor = Exception.class)
    public void requestRefund(String orderNo, Long memberId, String reason) {
        GdPaymentOrder ord = payOrderMapper.selectOne(new LambdaQueryWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, orderNo));
        if (ord == null || !ord.getMemberId().equals(memberId)) throw new BizException("订单不存在");
        if (ord.getPayStatus() != 1) throw new BizException("当前状态不可申请退款");
        if (ord.getBizType() == 1) {
            GdEvent ev = eventMapper.selectById(ord.getBizId());
            if (ev != null && ev.getStatus() != 0) throw new BizException("赛事已开赛或已结束，不支持自助退费");
            signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                    .eq(GdEventSignup::getPaymentOrderNo, orderNo).set(GdEventSignup::getPayStatus, 2));
        }
        ord.setPayStatus(2);
        ord.setRefundReason(reason == null || reason.isBlank() ? "赛前个人行程变更申请退款" : reason);
        payOrderMapper.updateById(ord);
    }

    /** 管理员审核退款（同意/驳回） */
    @Transactional(rollbackFor = Exception.class)
    public void auditRefund(Long id, boolean approve, String remark) {
        GdPaymentOrder ord = payOrderMapper.selectById(id);
        if (ord == null) throw new BizException("订单不存在");
        if (ord.getPayStatus() != 2 && !(approve && ord.getPayStatus() == 1))
            throw new BizException("当前订单状态不支持退款审核");
        if (approve) {
            ord.setPayStatus(3);
            ord.setRefundTime(LocalDateTime.now());
            ord.setRefundReason((ord.getRefundReason() == null ? "" : ord.getRefundReason() + " | ") + "审核通过：" + (remark == null ? "原路模拟退回" : remark));
            payOrderMapper.updateById(ord);
            // 退回使用的优惠券
            if (ord.getCouponIds() != null && !ord.getCouponIds().isBlank()) {
                for (String s : ord.getCouponIds().split(",")) {
                    couponMapper.update(null, new LambdaUpdateWrapper<GdMemberCoupon>()
                            .eq(GdMemberCoupon::getId, Long.valueOf(s.trim())).set(GdMemberCoupon::getStatus, 0).set(GdMemberCoupon::getUseTime, null));
                }
            }
            if (ord.getBizType() == 1) {
                int n = signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                        .eq(GdEventSignup::getPaymentOrderNo, ord.getOrderNo()).eq(GdEventSignup::getStatus, 0)
                        .set(GdEventSignup::getStatus, 1).set(GdEventSignup::getPayStatus, 3));
                if (n > 0) {
                    eventMapper.update(null, new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, ord.getBizId())
                            .setSql("signup_count = GREATEST(signup_count - 1, 0)"));
                }
            }
            notifyService.send(ord.getMemberId(), NotifyService.TYPE_SYSTEM, "退款已原路退回",
                    "订单【" + ord.getOrderNo() + "】退款 ¥" + ord.getPayAmount() + " 已审核通过并模拟退回。", ord.getId(), false);
        } else {
            ord.setPayStatus(1);
            ord.setRefundReason("退款驳回：" + (remark == null ? "不符合退费条件" : remark));
            payOrderMapper.updateById(ord);
            if (ord.getBizType() == 1) {
                signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                        .eq(GdEventSignup::getPaymentOrderNo, ord.getOrderNo()).set(GdEventSignup::getPayStatus, 1));
            }
        }
    }

    /** 定时任务：关闭 15 分钟超时未支付的赛事订单并释放名额 */
    @Transactional(rollbackFor = Exception.class)
    public int closeExpiredPayOrders() {
        List<GdPaymentOrder> list = payOrderMapper.selectList(new LambdaQueryWrapper<GdPaymentOrder>()
                .eq(GdPaymentOrder::getPayStatus, 0).lt(GdPaymentOrder::getExpireTime, LocalDateTime.now()));
        int closed = 0;
        for (GdPaymentOrder o : list) {
            int u = payOrderMapper.update(null, new LambdaUpdateWrapper<GdPaymentOrder>()
                    .eq(GdPaymentOrder::getId, o.getId()).eq(GdPaymentOrder::getPayStatus, 0).set(GdPaymentOrder::getPayStatus, 4));
            if (u > 0) {
                if (o.getBizType() == 1) {
                    int sn = signupMapper.update(null, new LambdaUpdateWrapper<GdEventSignup>()
                            .eq(GdEventSignup::getPaymentOrderNo, o.getOrderNo()).eq(GdEventSignup::getStatus, 0)
                            .set(GdEventSignup::getStatus, 1).set(GdEventSignup::getPayStatus, 4));
                    if (sn > 0) {
                        eventMapper.update(null, new LambdaUpdateWrapper<GdEvent>().eq(GdEvent::getId, o.getBizId())
                                .setSql("signup_count = GREATEST(signup_count - 1, 0)"));
                    }
                }
                closed++;
            }
        }
        return closed;
    }

    // ==================== 3. 俱乐部/门店组织审核与加入 ====================
    @Transactional(rollbackFor = Exception.class)
    public void auditOrg(Long id, int auditStatus, String remark) {
        GdOrg org = orgMapper.selectById(id);
        if (org == null) throw new BizException("组织不存在");
        org.setAuditStatus(auditStatus);
        org.setAuditRemark(remark);
        org.setAuditTime(LocalDateTime.now());
        orgMapper.updateById(org);
        if (auditStatus == 1 && org.getOwnerMemberId() != null) {
            long exists = orgMemberMapper.selectCount(new LambdaQueryWrapper<GdOrgMember>()
                    .eq(GdOrgMember::getOrgId, id).eq(GdOrgMember::getMemberId, org.getOwnerMemberId()));
            if (exists == 0) {
                GdOrgMember om = new GdOrgMember();
                om.setOrgId(id); om.setMemberId(org.getOwnerMemberId()); om.setOrgRole(1); om.setJoinStatus(1); om.setRemark("入驻审核通过自动成为负责人");
                orgMemberMapper.insert(om);
            }
            notifyService.send(org.getOwnerMemberId(), NotifyService.TYPE_SYSTEM, "组织入驻审核通过",
                    "恭喜！您申请的【" + org.getName() + "】已通过官方审核。", id, false);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public boolean toggleJoinOrg(Long orgId, Long memberId) {
        GdOrg org = orgMapper.selectById(orgId);
        if (org == null || org.getAuditStatus() != 1 || org.getStatus() != 0) throw new BizException("组织不存在或暂未开放");
        GdOrgMember exist = orgMemberMapper.selectOne(new LambdaQueryWrapper<GdOrgMember>()
                .eq(GdOrgMember::getOrgId, orgId).eq(GdOrgMember::getMemberId, memberId));
        if (exist != null && exist.getJoinStatus() == 1) {
            if (Integer.valueOf(1).equals(exist.getOrgRole())) throw new BizException("负责人不可直接退出组织");
            exist.setJoinStatus(2);
            orgMemberMapper.updateById(exist);
            orgMapper.update(null, new LambdaUpdateWrapper<GdOrg>().eq(GdOrg::getId, orgId).setSql("member_count = GREATEST(member_count - 1, 1)"));
            return false;
        }
        if (exist == null) {
            GdOrgMember om = new GdOrgMember();
            om.setOrgId(orgId); om.setMemberId(memberId); om.setOrgRole(3); om.setJoinStatus(1);
            orgMemberMapper.insert(om);
        } else {
            exist.setJoinStatus(1);
            orgMemberMapper.updateById(exist);
        }
        orgMapper.update(null, new LambdaUpdateWrapper<GdOrg>().eq(GdOrg::getId, orgId).setSql("member_count = IFNULL(member_count,0) + 1"));
        return true;
    }

    // ==================== 4. 商家引流商品下单 & 核销 ====================
    @Transactional(rollbackFor = Exception.class)
    public GdMerchantOrder buyMerchantItem(Long itemId, int quantity, Long memberId, String remark) {
        if (quantity < 1 || quantity > 20) throw new BizException("购买份数需在 1-20 之间");
        GdMerchantItem item = itemMapper.selectById(itemId);
        if (item == null || item.getStatus() != 0) throw new BizException("商品不存在或已下架");
        boolean ok = itemMapper.update(null, new LambdaUpdateWrapper<GdMerchantItem>()
                .eq(GdMerchantItem::getId, itemId).ge(GdMerchantItem::getStock, quantity)
                .setSql("stock = stock - " + quantity + ", sold_count = sold_count + " + quantity)) > 0;
        if (!ok) throw new BizException("商品库存不足");

        BigDecimal total = item.getSalePrice().multiply(BigDecimal.valueOf(quantity));
        String orderNo = "MO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", new Random().nextInt(900) + 100);
        String verifyCode = "MC" + String.format("%06d", new Random().nextInt(900000) + 100000);

        GdMerchantOrder mo = new GdMerchantOrder();
        mo.setOrderNo(orderNo);
        mo.setItemId(itemId);
        mo.setItemName(item.getName());
        mo.setBaseId(item.getBaseId());
        mo.setMemberId(memberId);
        mo.setQuantity(quantity);
        mo.setPayAmount(total);
        mo.setVerifyCode(verifyCode);
        mo.setStatus(1); // 合规模拟支付即时到账待核销
        mo.setExpireTime(LocalDateTime.now().plusDays(item.getValidDays() == null ? 30 : item.getValidDays()));
        mo.setRemark(remark);
        merchantOrderMapper.insert(mo);

        // 同步记入统一支付流水
        GdPaymentOrder po = new GdPaymentOrder();
        po.setOrderNo("P" + orderNo);
        po.setBizType(2);
        po.setBizId(mo.getId());
        po.setBizTitle(item.getName() + " ×" + quantity);
        po.setMemberId(memberId);
        po.setFeeAmount(total);
        po.setDiscountAmount(BigDecimal.ZERO);
        po.setPayAmount(total);
        po.setPayStatus(1);
        po.setPayChannel(1);
        po.setTransactionId("SIM_WX_" + orderNo);
        po.setPayTime(LocalDateTime.now());
        payOrderMapper.insert(po);

        notifyService.send(memberId, NotifyService.TYPE_SYSTEM, "商家套餐下单成功",
                "已购【" + item.getName() + "】×" + quantity + "，到店核销码：" + verifyCode, mo.getId(), false);
        return mo;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdMerchantOrder verifyMerchantOrder(String verifyCode, Long orderId, Long scopeBaseId, String operator) {
        GdMerchantOrder mo = orderId != null ? merchantOrderMapper.selectById(orderId)
                : merchantOrderMapper.selectOne(new LambdaQueryWrapper<GdMerchantOrder>().eq(GdMerchantOrder::getVerifyCode, verifyCode == null ? "" : verifyCode.trim().toUpperCase()));
        if (mo == null) throw new BizException("未找到对应的商家核销订单");
        if (scopeBaseId != null && !scopeBaseId.equals(mo.getBaseId())) throw new BizException(403, "只能核销本基地的商家订单");
        if (mo.getStatus() == 2) throw new BizException("该核销码已使用过，请勿重复核销");
        if (mo.getStatus() != 1) throw new BizException("该订单状态不可核销");
        mo.setStatus(2);
        mo.setVerifyTime(LocalDateTime.now());
        mo.setVerifyBy(operator);
        merchantOrderMapper.updateById(mo);
        notifyService.send(mo.getMemberId(), NotifyService.TYPE_SYSTEM, "商家套餐核销成功",
                "【" + mo.getItemName() + "】（核销码 " + mo.getVerifyCode() + "）已核销完成，祝您竞技愉快！", mo.getId(), false);
        return mo;
    }

    @Transactional(rollbackFor = Exception.class)
    public void refundMerchantOrder(Long orderId, Long memberIdOrNull, String reason) {
        GdMerchantOrder mo = merchantOrderMapper.selectById(orderId);
        if (mo == null) throw new BizException("订单不存在");
        if (memberIdOrNull != null && !memberIdOrNull.equals(mo.getMemberId())) throw new BizException(403, "无权操作他人订单");
        if (mo.getStatus() != 1) throw new BizException("仅待核销订单支持退款");
        mo.setStatus(4);
        mo.setRemark(reason == null || reason.isBlank() ? "已模拟原路退款" : reason);
        merchantOrderMapper.updateById(mo);
        itemMapper.update(null, new LambdaUpdateWrapper<GdMerchantItem>().eq(GdMerchantItem::getId, mo.getItemId())
                .setSql("stock = stock + " + mo.getQuantity() + ", sold_count = GREATEST(sold_count - " + mo.getQuantity() + ", 0)"));
        payOrderMapper.update(null, new LambdaUpdateWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, "P" + mo.getOrderNo())
                .set(GdPaymentOrder::getPayStatus, 3).set(GdPaymentOrder::getRefundTime, LocalDateTime.now()));
    }

    // ==================== 5. 选手成长档案与年度战报 ====================
    public Map<String, Object> growthArchive(Long memberId) {
        GdMember m = memberMapper.selectById(memberId);
        if (m == null) throw new BizException("会员不存在");
        List<GdGrowthEvent> timeline = growthMapper.selectList(new LambdaQueryWrapper<GdGrowthEvent>()
                .eq(GdGrowthEvent::getMemberId, memberId).orderByDesc(GdGrowthEvent::getHappenTime));
        List<GdEventScore> scores = scoreMapper.selectList(new LambdaQueryWrapper<GdEventScore>()
                .eq(GdEventScore::getMemberId, memberId).orderByDesc(GdEventScore::getCreateTime));
        Map<Long, String> evNames = scores.isEmpty() ? Map.of() : eventMapper.selectBatchIds(scores.stream().map(GdEventScore::getEventId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(GdEvent::getId, GdEvent::getName));
        scores.forEach(s -> s.setEventName(evNames.getOrDefault(s.getEventId(), "官方赛事")));

        List<GdAward> awards = awardMapper.selectList(new LambdaQueryWrapper<GdAward>()
                .eq(GdAward::getMemberId, memberId).orderByDesc(GdAward::getIssueTime));
        awards.forEach(a -> {
            GdEvent ev = eventMapper.selectById(a.getEventId());
            if (ev != null) a.setEventName(ev.getName());
        });

        List<GdCourseSignup> cs = courseSignupMapper.selectList(new LambdaQueryWrapper<GdCourseSignup>()
                .eq(GdCourseSignup::getMemberId, memberId).ne(GdCourseSignup::getStatus, 1));
        List<GdCourse> courses = cs.isEmpty() ? List.of() : courseMapper.selectBatchIds(cs.stream().map(GdCourseSignup::getCourseId).collect(Collectors.toSet()));

        // 构建段位/积分成长曲线点（按时间升序）
        List<Map<String, Object>> curve = new ArrayList<>();
        List<GdGrowthEvent> asc = new ArrayList<>(timeline);
        Collections.reverse(asc);
        DateTimeFormatter md = DateTimeFormatter.ofPattern("M/d");
        for (GdGrowthEvent ge : asc) {
            curve.add(Map.of("label", ge.getHappenTime().format(md), "points", ge.getPointsSnapshot() == null ? 0 : ge.getPointsSnapshot(), "rank", ge.getRankLevel() == null ? 1 : ge.getRankLevel()));
        }
        if (curve.isEmpty()) {
            List<GdPointLog> pls = pointLogMapper.selectList(new LambdaQueryWrapper<GdPointLog>()
                    .eq(GdPointLog::getMemberId, memberId).orderByAsc(GdPointLog::getCreateTime).last("limit 12"));
            for (GdPointLog p : pls) {
                curve.add(Map.of("label", p.getCreateTime() == null ? "-" : p.getCreateTime().format(md), "points", p.getAfterPoints() == null ? 0 : p.getAfterPoints(), "rank", m.getRankLevel() == null ? 1 : m.getRankLevel()));
            }
        }
        if (curve.isEmpty()) {
            curve.add(Map.of("label", "起步", "points", 0, "rank", 1));
            curve.add(Map.of("label", "当前", "points", m.getPoints() == null ? 0 : m.getPoints(), "rank", m.getRankLevel() == null ? 1 : m.getRankLevel()));
        }

        // 年度战报汇总
        long totalMembers = Math.max(1, memberMapper.selectCount(null));
        long higher = memberMapper.selectCount(new LambdaQueryWrapper<GdMember>().gt(GdMember::getPoints, m.getPoints() == null ? 0 : m.getPoints()));
        int beatPct = (int) Math.min(99, Math.max(5, Math.round((totalMembers - higher) * 100.0 / totalMembers)));
        int bestRank = scores.stream().map(GdEventScore::getRanking).filter(Objects::nonNull).min(Integer::compareTo).orElse(0);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("member", m);
        res.put("curve", curve);
        res.put("timeline", timeline);
        res.put("eventFootprint", scores);
        res.put("awards", awards);
        res.put("courses", courses);
        res.put("summary", Map.of(
                "year", LocalDate.now().getYear(),
                "totalPoints", m.getPoints() == null ? 0 : m.getPoints(),
                "rankLevel", m.getRankLevel() == null ? 1 : m.getRankLevel(),
                "eventCount", scores.size(),
                "awardCount", awards.size(),
                "courseCount", courses.size(),
                "bestRank", bestRank,
                "beatPct", beatPct
        ));
        return res;
    }

    // ==================== 6. 集赞解锁优惠券 ====================
    @Transactional(rollbackFor = Exception.class)
    public GdCouponLike startLikeTask(Long templateId, Long memberId) {
        GdCouponTemplate tpl = templateMapper.selectById(templateId);
        if (tpl == null || tpl.getStatus() != 0 || !Integer.valueOf(1).equals(tpl.getPlayType()))
            throw new BizException("该优惠券不支持集赞解锁玩法");
        GdCouponLike existing = likeMapper.selectOne(new LambdaQueryWrapper<GdCouponLike>()
                .eq(GdCouponLike::getTemplateId, templateId).eq(GdCouponLike::getOwnerMemberId, memberId)
                .eq(GdCouponLike::getUnlocked, 0).gt(GdCouponLike::getExpireTime, LocalDateTime.now()).last("limit 1"));
        if (existing != null) { fillLike(List.of(existing)); return existing; }
        GdCouponLike task = new GdCouponLike();
        task.setTemplateId(templateId);
        task.setOwnerMemberId(memberId);
        task.setShareCode("LK" + String.format("%06d", new Random().nextInt(900000) + 100000));
        task.setLikedCount(0);
        task.setTargetCount(tpl.getLikeTarget() == null || tpl.getLikeTarget() < 1 ? 3 : tpl.getLikeTarget());
        task.setUnlocked(0);
        task.setHelperIds("");
        task.setHelperNames("");
        task.setExpireTime(LocalDateTime.now().plusDays(7));
        likeMapper.insert(task);
        fillLike(List.of(task));
        return task;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> boostLikeTask(String shareCode, Long helperMemberId, String helperNickOverride) {
        GdCouponLike task = likeMapper.selectOne(new LambdaQueryWrapper<GdCouponLike>().eq(GdCouponLike::getShareCode, shareCode.trim().toUpperCase()));
        if (task == null) throw new BizException("未找到该集赞助力任务");
        if (task.getUnlocked() == 1) throw new BizException("该任务已集满赞并成功解锁发券");
        if (task.getExpireTime().isBefore(LocalDateTime.now())) throw new BizException("该集赞任务已过期");

        String helperKey = helperNickOverride != null && !helperNickOverride.isBlank()
                ? "SIM_" + System.currentTimeMillis() % 100000
                : String.valueOf(helperMemberId);
        List<String> ids = task.getHelperIds() == null || task.getHelperIds().isBlank()
                ? new ArrayList<>() : new ArrayList<>(Arrays.asList(task.getHelperIds().split(",")));
        if (helperNickOverride == null && helperMemberId != null) {
            if (helperMemberId.equals(task.getOwnerMemberId())) throw new BizException("不能给自己点赞，请分享给牌友或使用“模拟牌友助力”体验");
            if (ids.contains(helperKey)) throw new BizException("您已经为好友点过赞啦");
        }
        String helperName = helperNickOverride;
        if (helperName == null || helperName.isBlank()) {
            GdMember hm = memberMapper.selectById(helperMemberId);
            helperName = hm != null ? hm.getNickname() : "热心牌友";
        }
        ids.add(helperKey);
        List<String> names = task.getHelperNames() == null || task.getHelperNames().isBlank()
                ? new ArrayList<>() : new ArrayList<>(Arrays.asList(task.getHelperNames().split(",")));
        names.add(helperName);

        task.setHelperIds(String.join(",", ids));
        task.setHelperNames(String.join(",", names));
        task.setLikedCount(task.getLikedCount() + 1);
        boolean justUnlocked = false;
        if (task.getLikedCount() >= task.getTargetCount()) {
            task.setUnlocked(1);
            couponBizService.issue(task.getTemplateId(), task.getOwnerMemberId(), CouponBizService.SOURCE_ACTIVITY);
            justUnlocked = true;
        }
        likeMapper.updateById(task);
        fillLike(List.of(task));
        return Map.of("task", task, "unlocked", justUnlocked,
                "msg", justUnlocked ? "集赞达标！优惠券已自动发放至账户" : ("助力成功！还差 " + (task.getTargetCount() - task.getLikedCount()) + " 个赞解锁"));
    }

    public void fillLike(List<GdCouponLike> list) {
        if (list.isEmpty()) return;
        Map<Long, GdCouponTemplate> tMap = templateMapper.selectBatchIds(list.stream().map(GdCouponLike::getTemplateId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(GdCouponTemplate::getId, x -> x));
        Map<Long, String> mMap = memberMapper.selectBatchIds(list.stream().map(GdCouponLike::getOwnerMemberId).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(GdMember::getId, GdMember::getNickname));
        for (GdCouponLike x : list) {
            GdCouponTemplate t = tMap.get(x.getTemplateId());
            if (t != null) {
                x.setTemplateName(t.getName());
                x.setDiscountAmount(t.getDiscountAmount());
                x.setStackGroup(t.getStackGroup());
            }
            x.setOwnerName(mMap.getOrDefault(x.getOwnerMemberId(), "牌友"));
        }
    }

    /** 辅助：查询组织名称映射 */
    public Map<Long, String> orgNameMap(Collection<Long> ids) {
        Set<Long> set = ids.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (set.isEmpty()) return Map.of();
        return orgMapper.selectBatchIds(set).stream().collect(Collectors.toMap(GdOrg::getId, GdOrg::getName));
    }
}
