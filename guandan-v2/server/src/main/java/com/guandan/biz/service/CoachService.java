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
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/** 掼蛋陪打：入驻审核、收费标准、预约、支付、确认、完成、评价、退款 */
@Service
@RequiredArgsConstructor
public class CoachService {
    /** 陪打师状态：0 待审核 1 接单中 2 已驳回 3 暂停接单 */
    public static final int C_PENDING = 0, C_ACTIVE = 1, C_REJECTED = 2, C_PAUSED = 3;
    /** 预约状态：0 待支付 1 待确认 2 已确认 3 已完成 4 已取消 5 已拒绝 */
    public static final int B_UNPAID = 0, B_WAIT = 1, B_CONFIRMED = 2, B_DONE = 3, B_CANCELED = 4, B_REJECTED = 5;
    public static final int PAY_BIZ_COACH = 4;
    private static final DateTimeFormatter NO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final GdCoachMapper coachMapper;
    private final GdCoachLevelMapper levelMapper;
    private final GdCoachBookingMapper bookingMapper;
    private final GdMemberMapper memberMapper;
    private final GdPaymentOrderMapper payOrderMapper;
    private final BalanceService balanceService;
    private final NotifyService notifyService;
    private final ComplianceService complianceService;
    private final ConfigService configService;

    // ==================== 收费标准 ====================
    public List<GdCoachLevel> levels() {
        return levelMapper.selectList(new LambdaQueryWrapper<GdCoachLevel>().eq(GdCoachLevel::getStatus, 0).orderByAsc(GdCoachLevel::getLevel));
    }

    public GdCoachLevel level(Integer level) {
        GdCoachLevel l = level == null ? null : levelMapper.selectOne(new LambdaQueryWrapper<GdCoachLevel>().eq(GdCoachLevel::getLevel, level).last("limit 1"));
        if (l == null || !Integer.valueOf(0).equals(l.getStatus())) throw new BizException("该陪打等级暂未开放");
        return l;
    }

    /** 补全等级名称、价格 */
    public void fill(List<GdCoach> l) {
        if (l.isEmpty()) return;
        Map<Integer, GdCoachLevel> lv = levelMapper.selectList(null).stream().collect(Collectors.toMap(GdCoachLevel::getLevel, x -> x, (a, b) -> a));
        for (GdCoach c : l) {
            GdCoachLevel x = lv.get(c.getLevel() == null ? c.getApplyLevel() : c.getLevel());
            if (x != null) { c.setLevelName(x.getName()); c.setPriceHour(x.getPriceHour()); c.setMinHours(x.getMinHours()); }
        }
    }

    // ==================== 陪打师 ====================
    public GdCoach coach(Long id) {
        GdCoach c = coachMapper.selectById(id);
        if (c == null) throw new BizException("陪打师不存在");
        return c;
    }

    public GdCoach byMember(Long memberId) {
        return coachMapper.selectOne(new LambdaQueryWrapper<GdCoach>().eq(GdCoach::getMemberId, memberId).last("limit 1"));
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    /** 会员申请入驻 / 修改资料：资料变化后重新进入待审核（暂停接单状态下修改资料保持原状态由后台复核） */
    @Transactional(rollbackFor = Exception.class)
    public GdCoach apply(Long memberId, GdCoach in) {
        if (blank(in.getName())) throw new BizException("请填写展示名");
        if (blank(in.getAreas())) throw new BizException("请填写可陪打区域");
        if (in.getApplyLevel() == null) throw new BizException("请选择申请的陪打等级");
        level(in.getApplyLevel());
        validateSchedule(in.getWeekdays(), in.getTimeStart(), in.getTimeEnd());
        complianceService.check(in.getName(), in.getIntro(), in.getTalents(), in.getHonors(), in.getSkills());
        GdCoach old = byMember(memberId);
        GdCoach c = old == null ? new GdCoach() : old;
        c.setMemberId(memberId);
        c.setName(in.getName().trim()); c.setAvatar(in.getAvatar()); c.setPhotos(in.getPhotos()); c.setGender(in.getGender());
        c.setPlayYears(in.getPlayYears()); c.setCity(in.getCity()); c.setAreas(in.getAreas()); c.setIntro(in.getIntro());
        c.setSkills(in.getSkills()); c.setTalents(in.getTalents()); c.setHonors(in.getHonors());
        c.setAbilitySkill(score(in.getAbilitySkill())); c.setAbilityCoop(score(in.getAbilityCoop()));
        c.setAbilityTeach(score(in.getAbilityTeach())); c.setAbilityMind(score(in.getAbilityMind()));
        c.setWeekdays(in.getWeekdays()); c.setTimeStart(in.getTimeStart()); c.setTimeEnd(in.getTimeEnd());
        c.setApplyLevel(in.getApplyLevel());
        if (old == null) {
            c.setStatus(C_PENDING); c.setRating(new BigDecimal("5.0")); c.setRatingCount(0); c.setOrderCount(0); c.setRecommend(0); c.setSort(0);
            coachMapper.insert(c);
        } else {
            // 已入驻的陪打师只改展示资料不影响接单；申请更高等级或被驳回后重新提交才进入待审核
            boolean needAudit = old.getStatus() == C_REJECTED || old.getStatus() == C_PENDING || !Objects.equals(old.getLevel(), in.getApplyLevel());
            if (needAudit) { c.setStatus(old.getLevel() == null || old.getStatus() == C_REJECTED ? C_PENDING : old.getStatus()); c.setAuditRemark(old.getLevel() != null && !Objects.equals(old.getLevel(), in.getApplyLevel()) ? "申请调整等级，待审核" : null); }
            coachMapper.updateById(c);
        }
        return coachMapper.selectById(c.getId());
    }

    private static Integer score(Integer v) { return v == null ? null : Math.max(0, Math.min(100, v)); }

    public static void validateSchedule(String weekdays, String start, String end) {
        if (blank(weekdays)) throw new BizException("请选择可预约的星期");
        for (String d : weekdays.split(",")) {
            int x; try { x = Integer.parseInt(d.trim()); } catch (NumberFormatException e) { throw new BizException("可预约星期格式有误"); }
            if (x < 1 || x > 7) throw new BizException("可预约星期格式有误");
        }
        LocalTime s = parse(start), e = parse(end);
        if (!e.isAfter(s)) throw new BizException("可预约结束时间需晚于开始时间");
    }

    public static LocalTime parse(String t) {
        try { return LocalTime.parse(t.length() == 4 ? "0" + t : t); } catch (Exception ex) { throw new BizException("时间格式应为 HH:mm"); }
    }

    /** 后台审核：通过时确定等级（默认按申请等级） */
    @Transactional(rollbackFor = Exception.class)
    public void audit(Long id, boolean pass, Integer level, String remark) {
        GdCoach c = coach(id);
        if (pass) {
            Integer lv = level != null ? level : c.getApplyLevel();
            level(lv);
            coachMapper.update(null, new LambdaUpdateWrapper<GdCoach>().eq(GdCoach::getId, id).set(GdCoach::getStatus, C_ACTIVE).set(GdCoach::getLevel, lv)
                    .set(GdCoach::getApplyLevel, lv).set(GdCoach::getAuditRemark, blank(remark) ? "审核通过" : remark).set(GdCoach::getAuditTime, LocalDateTime.now()));
            notifyService.send(c.getMemberId(), NotifyService.TYPE_AUDIT, "陪打师入驻审核通过", "你已成为【" + level(lv).getName() + "】陪打师，可在“我的 → 陪打工作台”管理预约", id, true);
        } else {
            boolean wasActive = c.getLevel() != null && c.getStatus() != C_PENDING;
            coachMapper.update(null, new LambdaUpdateWrapper<GdCoach>().eq(GdCoach::getId, id)
                    .set(GdCoach::getStatus, wasActive ? c.getStatus() : C_REJECTED).set(GdCoach::getApplyLevel, wasActive ? c.getLevel() : c.getApplyLevel())
                    .set(GdCoach::getAuditRemark, remark).set(GdCoach::getAuditTime, LocalDateTime.now()));
            notifyService.send(c.getMemberId(), NotifyService.TYPE_AUDIT, wasActive ? "陪打等级调整未通过" : "陪打师入驻未通过", "原因：" + remark, id, true);
        }
    }

    /** 陪打师自己暂停 / 恢复接单 */
    public void setOpen(Long memberId, boolean open) {
        GdCoach c = byMember(memberId);
        if (c == null || c.getLevel() == null || (c.getStatus() != C_ACTIVE && c.getStatus() != C_PAUSED)) throw new BizException("审核通过后才能设置接单状态");
        coachMapper.update(null, new LambdaUpdateWrapper<GdCoach>().eq(GdCoach::getId, c.getId()).set(GdCoach::getStatus, open ? C_ACTIVE : C_PAUSED));
    }

    /** 某天已被占用的时段（待支付未超时、待确认、已确认） */
    public List<Map<String, Object>> busy(Long coachId, LocalDate date) {
        List<Map<String, Object>> r = new ArrayList<>();
        for (GdCoachBooking b : active(coachId, date)) r.add(Map.of("start", b.getStartTime(), "end", parse(b.getStartTime()).plusHours(b.getHours()).toString(), "status", b.getStatus()));
        r.sort(Comparator.comparing(x -> (String) x.get("start")));
        return r;
    }

    private List<GdCoachBooking> active(Long coachId, LocalDate date) {
        LocalDateTime holdFrom = LocalDateTime.now().minusMinutes(payMinutes());
        return bookingMapper.selectList(new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getCoachId, coachId).eq(GdCoachBooking::getBookDate, date)
                .and(w -> w.in(GdCoachBooking::getStatus, B_WAIT, B_CONFIRMED).or(x -> x.eq(GdCoachBooking::getStatus, B_UNPAID).ge(GdCoachBooking::getCreateTime, holdFrom))));
    }

    private int payMinutes() { return (int) configService.getLong("gd.coach.payMinutes", 15L); }

    // ==================== 预约 ====================
    @Transactional(rollbackFor = Exception.class)
    public GdCoachBooking book(Long memberId, Long coachId, LocalDate date, String startTime, Integer hours, String area, String address, String phone, String remark) {
        GdCoach c = coach(coachId);
        if (c.getStatus() != C_ACTIVE || c.getLevel() == null) throw new BizException("该陪打师暂不接单");
        if (memberId.equals(c.getMemberId())) throw new BizException("不能预约自己");
        if (date == null || blank(startTime) || hours == null) throw new BizException("请选择预约日期、开始时间和时长");
        GdCoachLevel lv = level(c.getLevel());
        int min = lv.getMinHours() == null ? 1 : lv.getMinHours(), max = lv.getMaxHours() == null ? 8 : lv.getMaxHours();
        if (hours < min) throw new BizException(lv.getName() + "陪打 " + min + " 小时起订");
        if (hours > max) throw new BizException("单次最多预约 " + max + " 小时");
        LocalTime s = parse(startTime), e = s.plusHours(hours);
        if (!e.isAfter(s)) throw new BizException("陪打需在当天结束，请调整开始时间或时长");
        LocalDateTime startAt = LocalDateTime.of(date, s);
        if (!startAt.isAfter(LocalDateTime.now().plusMinutes(configService.getLong("gd.coach.advanceMinutes", 60L))))
            throw new BizException("请至少提前 " + configService.getLong("gd.coach.advanceMinutes", 60L) + " 分钟预约");
        if (date.isAfter(LocalDate.now().plusDays(configService.getLong("gd.coach.bookDays", 14L)))) throw new BizException("最多可预约 " + configService.getLong("gd.coach.bookDays", 14L) + " 天内的时段");
        int dow = date.getDayOfWeek().getValue();
        if (Arrays.stream(c.getWeekdays().split(",")).map(String::trim).noneMatch(x -> x.equals(String.valueOf(dow)))) throw new BizException("陪打师该日不接单，请查看可预约时间");
        LocalTime ws = parse(c.getTimeStart()), we = parse(c.getTimeEnd());
        if (s.isBefore(ws) || e.isAfter(we)) throw new BizException("请在陪打师可预约时段 " + c.getTimeStart() + "-" + c.getTimeEnd() + " 内预约");
        for (GdCoachBooking b : active(coachId, date)) {
            LocalTime bs = parse(b.getStartTime()), be = bs.plusHours(b.getHours());
            if (s.isBefore(be) && bs.isBefore(e)) throw new BizException("该时段已被预约（" + b.getStartTime() + "-" + be + "），请换个时间");
        }
        // 同一会员同一时间不能约两个陪打
        for (GdCoachBooking b : bookingMapper.selectList(new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getMemberId, memberId).eq(GdCoachBooking::getBookDate, date).in(GdCoachBooking::getStatus, B_WAIT, B_CONFIRMED))) {
            LocalTime bs = parse(b.getStartTime()), be = bs.plusHours(b.getHours());
            if (s.isBefore(be) && bs.isBefore(e)) throw new BizException("你在该时段已有其他陪打预约");
        }
        if (blank(area)) area = c.getAreas().split("[,，、]")[0];
        if (blank(phone)) { GdMember m = memberMapper.selectById(memberId); phone = m == null ? null : m.getPhone(); }
        complianceService.check(address, remark);
        GdCoachBooking b = new GdCoachBooking();
        b.setBookingNo("C" + LocalDateTime.now().format(NO) + String.format("%04d", new Random().nextInt(10000)));
        b.setMemberId(memberId); b.setCoachId(coachId); b.setLevel(c.getLevel()); b.setUnitPrice(lv.getPriceHour());
        b.setBookDate(date); b.setStartTime(s.toString()); b.setHours(hours); b.setArea(area); b.setAddress(address); b.setContactPhone(phone);
        b.setAmount(lv.getPriceHour().multiply(BigDecimal.valueOf(hours)).setScale(2, RoundingMode.HALF_UP));
        BigDecimal rate = lv.getCommissionRate() == null ? BigDecimal.ZERO : lv.getCommissionRate();
        b.setCommissionAmount(b.getAmount().multiply(rate).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        b.setStatus(B_UNPAID); b.setRemark(remark);
        bookingMapper.insert(b);
        return b;
    }

    private GdCoachBooking booking(Long id) {
        GdCoachBooking b = bookingMapper.selectById(id);
        if (b == null) throw new BizException("预约不存在");
        return b;
    }

    @Transactional(rollbackFor = Exception.class)
    public GdCoachBooking pay(String bookingNo, Long memberId, int channel) {
        GdCoachBooking b = bookingMapper.selectOne(new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getBookingNo, bookingNo));
        if (b == null || !b.getMemberId().equals(memberId)) throw new BizException("预约不存在");
        if (b.getStatus() != B_UNPAID) throw new BizException("预约不是待支付状态");
        if (b.getCreateTime() != null && b.getCreateTime().isBefore(LocalDateTime.now().minusMinutes(payMinutes()))) throw new BizException("支付已超时，请重新预约");
        GdCoach c = coach(b.getCoachId());
        if (channel == BalanceService.CH_BALANCE) balanceService.pay(memberId, b.getAmount(), BalanceService.T_COACH, bookingNo, "陪打：" + c.getName() + " " + b.getBookDate() + " " + b.getStartTime() + " " + b.getHours() + "小时");
        String tx = (channel == BalanceService.CH_BALANCE ? "BAL" : "MOCK") + System.currentTimeMillis();
        int n = bookingMapper.update(null, new LambdaUpdateWrapper<GdCoachBooking>().eq(GdCoachBooking::getId, b.getId()).eq(GdCoachBooking::getStatus, B_UNPAID)
                .set(GdCoachBooking::getStatus, B_WAIT).set(GdCoachBooking::getPayChannel, channel).set(GdCoachBooking::getPayTime, LocalDateTime.now()).set(GdCoachBooking::getTransactionNo, tx));
        if (n == 0) throw new BizException("预约已处理");
        GdPaymentOrder po = new GdPaymentOrder();
        po.setOrderNo("P" + bookingNo); po.setBizType(PAY_BIZ_COACH); po.setBizId(b.getId());
        po.setBizTitle("陪打预约：" + c.getName() + " " + b.getBookDate() + " " + b.getStartTime() + "（" + b.getHours() + "小时）");
        po.setMemberId(memberId); po.setFeeAmount(b.getAmount()); po.setDiscountAmount(BigDecimal.ZERO); po.setPayAmount(b.getAmount());
        po.setPayStatus(1); po.setPayChannel(channel); po.setTransactionId(tx); po.setPayTime(LocalDateTime.now());
        payOrderMapper.insert(po);
        GdMember m = memberMapper.selectById(memberId);
        notifyService.send(c.getMemberId(), NotifyService.TYPE_SYSTEM, "新的陪打预约", (m == null ? "牌友" : m.getNickname()) + " 预约了你 " + b.getBookDate() + " " + b.getStartTime() + " 起 " + b.getHours() + " 小时（" + b.getArea() + "），请尽快确认", b.getId(), true);
        return bookingMapper.selectById(b.getId());
    }

    /** 退款并关闭：取消（会员/后台）或拒绝（陪打师） */
    private void close(GdCoachBooking b, int toStatus, String reason) {
        boolean paid = b.getStatus() == B_WAIT || b.getStatus() == B_CONFIRMED;
        int n = bookingMapper.update(null, new LambdaUpdateWrapper<GdCoachBooking>().eq(GdCoachBooking::getId, b.getId()).eq(GdCoachBooking::getStatus, b.getStatus())
                .set(GdCoachBooking::getStatus, toStatus).set(GdCoachBooking::getCancelReason, reason));
        if (n == 0) throw new BizException("预约状态已变化，请刷新");
        if (paid) {
            if (Integer.valueOf(BalanceService.CH_BALANCE).equals(b.getPayChannel()))
                balanceService.change(b.getMemberId(), b.getAmount(), BalanceService.T_RETURN, b.getBookingNo(), "陪打预约退款");
            payOrderMapper.update(null, new LambdaUpdateWrapper<GdPaymentOrder>().eq(GdPaymentOrder::getOrderNo, "P" + b.getBookingNo())
                    .set(GdPaymentOrder::getPayStatus, 3).set(GdPaymentOrder::getRefundTime, LocalDateTime.now()).set(GdPaymentOrder::getRefundReason, reason));
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelByMember(Long id, Long memberId, String reason) {
        GdCoachBooking b = booking(id);
        if (!b.getMemberId().equals(memberId)) throw new BizException("预约不存在");
        if (b.getStatus() != B_UNPAID && b.getStatus() != B_WAIT && b.getStatus() != B_CONFIRMED) throw new BizException("当前状态不能取消");
        if (b.getStatus() == B_CONFIRMED) {
            long h = configService.getLong("gd.coach.cancelHours", 2L);
            if (LocalDateTime.of(b.getBookDate(), parse(b.getStartTime())).minusHours(h).isBefore(LocalDateTime.now()))
                throw new BizException("陪打师已确认，开始前 " + h + " 小时内不能自行取消，请联系客服");
        }
        String r = blank(reason) ? "会员取消" : reason;
        close(b, B_CANCELED, r);
        if (b.getStatus() != B_UNPAID) {
            GdCoach c = coach(b.getCoachId());
            notifyService.send(c.getMemberId(), NotifyService.TYPE_SYSTEM, "陪打预约已取消", b.getBookDate() + " " + b.getStartTime() + " 的预约已被牌友取消：" + r, b.getId(), true);
            notifyService.send(memberId, NotifyService.TYPE_SYSTEM, "陪打预约已取消", "¥" + BalanceService.money(b.getAmount()) + (Integer.valueOf(BalanceService.CH_BALANCE).equals(b.getPayChannel()) ? " 已退回余额" : " 已原路退回"), b.getId(), false);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancelByAdmin(Long id, String reason) {
        GdCoachBooking b = booking(id);
        if (b.getStatus() != B_UNPAID && b.getStatus() != B_WAIT && b.getStatus() != B_CONFIRMED) throw new BizException("当前状态不能取消");
        close(b, B_CANCELED, "平台取消：" + reason);
        notifyService.send(b.getMemberId(), NotifyService.TYPE_SYSTEM, "陪打预约已取消", b.getBookDate() + " " + b.getStartTime() + " 的陪打预约已由平台取消（" + reason + "），已付款项全额退回", b.getId(), true);
    }

    private GdCoachBooking mine(Long id, Long coachMemberId) {
        GdCoachBooking b = booking(id);
        GdCoach c = byMember(coachMemberId);
        if (c == null || !c.getId().equals(b.getCoachId())) throw new BizException("预约不存在");
        return b;
    }

    @Transactional(rollbackFor = Exception.class)
    public void confirm(Long id, Long coachMemberId) {
        GdCoachBooking b = mine(id, coachMemberId);
        int n = bookingMapper.update(null, new LambdaUpdateWrapper<GdCoachBooking>().eq(GdCoachBooking::getId, id).eq(GdCoachBooking::getStatus, B_WAIT).set(GdCoachBooking::getStatus, B_CONFIRMED));
        if (n == 0) throw new BizException("只有待确认的预约可以确认");
        notifyService.send(b.getMemberId(), NotifyService.TYPE_SYSTEM, "陪打师已确认预约", coach(b.getCoachId()).getName() + " 已确认 " + b.getBookDate() + " " + b.getStartTime() + " 的陪打，请按时到场", id, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public void reject(Long id, Long coachMemberId, String reason) {
        GdCoachBooking b = mine(id, coachMemberId);
        if (b.getStatus() != B_WAIT) throw new BizException("只有待确认的预约可以拒绝");
        String r = blank(reason) ? "陪打师时间冲突" : reason;
        close(b, B_REJECTED, r);
        notifyService.send(b.getMemberId(), NotifyService.TYPE_SYSTEM, "陪打预约未被接受", coach(b.getCoachId()).getName() + " 无法接受 " + b.getBookDate() + " 的预约（" + r + "），¥" + BalanceService.money(b.getAmount()) + " 已全额退回", id, true);
    }

    /** 陪打结束后由陪打师或会员确认完成 */
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long id, Long operatorMemberId, boolean byCoach) {
        GdCoachBooking b = byCoach ? mine(id, operatorMemberId) : booking(id);
        if (!byCoach && !b.getMemberId().equals(operatorMemberId)) throw new BizException("预约不存在");
        if (b.getStatus() != B_CONFIRMED) throw new BizException("只有已确认的预约可以完成");
        if (LocalDateTime.of(b.getBookDate(), parse(b.getStartTime())).isAfter(LocalDateTime.now())) throw new BizException("陪打开始后才能确认完成");
        doFinish(b);
    }

    private void doFinish(GdCoachBooking b) {
        int n = bookingMapper.update(null, new LambdaUpdateWrapper<GdCoachBooking>().eq(GdCoachBooking::getId, b.getId()).eq(GdCoachBooking::getStatus, B_CONFIRMED)
                .set(GdCoachBooking::getStatus, B_DONE).set(GdCoachBooking::getFinishTime, LocalDateTime.now()));
        if (n == 0) return;
        coachMapper.update(null, new LambdaUpdateWrapper<GdCoach>().eq(GdCoach::getId, b.getCoachId()).setSql("order_count = IFNULL(order_count,0) + 1"));
        notifyService.send(b.getMemberId(), NotifyService.TYPE_SYSTEM, "陪打已完成", "感谢使用掼蛋陪打，去“我的陪打预约”给陪打师打个分吧", b.getId(), false);
    }

    @Transactional(rollbackFor = Exception.class)
    public void review(Long id, Long memberId, Integer rating, String review) {
        GdCoachBooking b = booking(id);
        if (!b.getMemberId().equals(memberId)) throw new BizException("预约不存在");
        if (b.getStatus() != B_DONE) throw new BizException("陪打完成后才能评价");
        if (b.getRating() != null) throw new BizException("已经评价过了");
        if (rating == null || rating < 1 || rating > 5) throw new BizException("评分为 1-5 星");
        complianceService.check(review);
        int n = bookingMapper.update(null, new LambdaUpdateWrapper<GdCoachBooking>().eq(GdCoachBooking::getId, id).isNull(GdCoachBooking::getRating)
                .set(GdCoachBooking::getRating, rating).set(GdCoachBooking::getReview, review).set(GdCoachBooking::getReviewTime, LocalDateTime.now()));
        if (n == 0) throw new BizException("已经评价过了");
        // 增量更新平均分：新均分 = (旧均分 × 旧评价数 + 本次) / (旧评价数 + 1)
        GdCoach c = coach(b.getCoachId());
        int cnt = c.getRatingCount() == null ? 0 : c.getRatingCount();
        BigDecimal old = c.getRating() == null ? BigDecimal.valueOf(5) : c.getRating();
        BigDecimal avg = old.multiply(BigDecimal.valueOf(cnt)).add(BigDecimal.valueOf(rating)).divide(BigDecimal.valueOf(cnt + 1L), 1, RoundingMode.HALF_UP);
        coachMapper.update(null, new LambdaUpdateWrapper<GdCoach>().eq(GdCoach::getId, c.getId()).eq(GdCoach::getRatingCount, c.getRatingCount())
                .set(GdCoach::getRating, avg).set(GdCoach::getRatingCount, cnt + 1));
    }

    /** 定时任务：关闭超时未支付；已确认且结束超过 24 小时自动完成；待确认到开始时间仍未确认则自动退款 */
    @Transactional(rollbackFor = Exception.class)
    public int expire() {
        LocalDateTime now = LocalDateTime.now();
        int a = bookingMapper.update(null, new LambdaUpdateWrapper<GdCoachBooking>().eq(GdCoachBooking::getStatus, B_UNPAID)
                .lt(GdCoachBooking::getCreateTime, now.minusMinutes(payMinutes())).set(GdCoachBooking::getStatus, B_CANCELED).set(GdCoachBooking::getCancelReason, "超时未支付"));
        for (GdCoachBooking b : bookingMapper.selectList(new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getStatus, B_WAIT).le(GdCoachBooking::getBookDate, now.toLocalDate()))) {
            if (LocalDateTime.of(b.getBookDate(), parse(b.getStartTime())).isAfter(now)) continue;
            close(b, B_CANCELED, "陪打师未及时确认，系统自动退款");
            notifyService.send(b.getMemberId(), NotifyService.TYPE_SYSTEM, "陪打预约已自动取消", "陪打师未在开始前确认，¥" + BalanceService.money(b.getAmount()) + " 已全额退回", b.getId(), true);
            a++;
        }
        for (GdCoachBooking b : bookingMapper.selectList(new LambdaQueryWrapper<GdCoachBooking>().eq(GdCoachBooking::getStatus, B_CONFIRMED).le(GdCoachBooking::getBookDate, now.toLocalDate()))) {
            if (LocalDateTime.of(b.getBookDate(), parse(b.getStartTime())).plusHours(b.getHours() + 24L).isAfter(now)) continue;
            doFinish(b); a++;
        }
        return a;
    }

    /** 列表补全会员与陪打师名称 */
    public void fillBookings(List<GdCoachBooking> l) {
        if (l.isEmpty()) return;
        Set<Long> cids = l.stream().map(GdCoachBooking::getCoachId).collect(Collectors.toSet());
        Map<Long, GdCoach> cs = coachMapper.selectBatchIds(cids).stream().collect(Collectors.toMap(GdCoach::getId, x -> x));
        Set<Long> mids = l.stream().map(GdCoachBooking::getMemberId).collect(Collectors.toSet());
        Map<Long, GdMember> ms = memberMapper.selectBatchIds(mids).stream().collect(Collectors.toMap(GdMember::getId, x -> x));
        for (GdCoachBooking b : l) {
            GdCoach c = cs.get(b.getCoachId());
            b.setCoachName(c == null ? "-" : c.getName()); b.setCoachAvatar(c == null ? null : c.getAvatar());
            GdMember m = ms.get(b.getMemberId());
            b.setMemberName(m == null ? "-" : m.getNickname());
        }
    }
}
