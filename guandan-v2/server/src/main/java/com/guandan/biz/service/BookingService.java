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

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 牌桌时段预约：基地维护牌桌与可预约时段 → 用户按时段订桌（约局满员后发起人可一键锁桌）
 * → 到店出示核销码，老板/后台扫码时一并完成到店核销（可同时扣会员卡次数或免费券）。
 */
@Service
@RequiredArgsConstructor
public class BookingService {
    public static final int BOOKED = 0, CHECKED_IN = 1, CANCELED = 2, EXPIRED = 3;
    private static final DateTimeFormatter NO = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("M月d日");
    private static final Random RND = new Random();
    private final GdBaseMapper baseMapper;
    private final GdBaseTableMapper tableMapper;
    private final GdTableBookingMapper bookingMapper;
    private final GdMatchMapper matchMapper;
    private final GdMemberMapper memberMapper;
    private final MatchBizService matchBizService;
    private final NotifyService notifyService;
    private final ConfigService configService;

    public List<String> slots(GdBase b) {
        String s = b.getBookingSlots();
        if (s == null || s.isBlank()) s = configService.get("gd.booking.slots", "10:00-14:00,14:00-18:00,18:00-22:00");
        List<String> r = new ArrayList<>();
        for (String x : s.replace("，", ",").split(",")) if (x.trim().matches("\\d{1,2}:\\d{2}-\\d{1,2}:\\d{2}")) r.add(x.trim());
        return r;
    }

    public static LocalDateTime[] range(LocalDate d, String slot) {
        String[] p = slot.split("-");
        return new LocalDateTime[]{at(d, p[0]), at(d, p[1])};
    }

    private static LocalDateTime at(LocalDate d, String hm) {
        String[] x = hm.split(":");
        int h = Integer.parseInt(x[0]), m = Integer.parseInt(x[1]);
        return h >= 24 ? d.plusDays(1).atTime(h - 24, m) : d.atTime(h, m);
    }

    public GdBase base(Long id) {
        GdBase b = baseMapper.selectById(id);
        if (b == null) throw new BizException("基地不存在");
        return b;
    }

    /** 某基地某日的牌桌 × 时段占用情况 */
    public Map<String, Object> availability(Long baseId, LocalDate date, Long memberId) {
        GdBase b = base(baseId);
        List<String> slots = slots(b);
        List<GdBaseTable> tables = tableMapper.selectList(new LambdaQueryWrapper<GdBaseTable>().eq(GdBaseTable::getBaseId, baseId).eq(GdBaseTable::getStatus, 0)
                .orderByAsc(GdBaseTable::getSort).orderByAsc(GdBaseTable::getId));
        Map<String, GdTableBooking> used = new HashMap<>();
        bookingMapper.selectList(new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getBaseId, baseId).eq(GdTableBooking::getBookDate, date)
                .in(GdTableBooking::getStatus, BOOKED, CHECKED_IN)).forEach(x -> used.put(x.getTableId() + "|" + x.getSlot(), x));
        LocalDateTime now = LocalDateTime.now();
        List<Map<String, Object>> sl = new ArrayList<>();
        for (String s : slots) {
            LocalDateTime[] r = range(date, s);
            int free = 0;
            for (GdBaseTable t : tables) if (!used.containsKey(t.getId() + "|" + s)) free++;
            sl.add(Map.of("slot", s, "past", !r[1].isAfter(now.plusMinutes(30)), "free", free));
        }
        List<Map<String, Object>> tl = new ArrayList<>();
        for (GdBaseTable t : tables) {
            List<Map<String, Object>> cells = new ArrayList<>();
            for (String s : slots) {
                GdTableBooking bk = used.get(t.getId() + "|" + s);
                cells.add(Map.of("slot", s, "free", bk == null, "mine", bk != null && memberId != null && memberId.equals(bk.getMemberId())));
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", t.getId()); m.put("tableName", t.getTableName()); m.put("tableType", t.getTableType());
            m.put("capacity", t.getCapacity()); m.put("price", t.getPrice()); m.put("remark", t.getRemark()); m.put("cells", cells);
            tl.add(m);
        }
        Map<String, Object> r = new LinkedHashMap<>();
        r.put("baseName", b.getName()); r.put("businessHours", b.getBusinessHours()); r.put("date", date.toString());
        r.put("maxDays", configService.getLong("gd.booking.maxDays", 7)); r.put("slots", sl); r.put("tables", tl);
        return r;
    }

    /** 预约牌桌 */
    @Transactional(rollbackFor = Exception.class)
    public GdTableBooking book(Long memberId, Long baseId, Long tableId, LocalDate date, String slot, Long matchId, Integer people, String remark, boolean admin) {
        GdBase b = base(baseId);
        if (!Integer.valueOf(0).equals(b.getStatus())) throw new BizException("该基地暂停营业");
        if (date == null || slot == null) throw new BizException("请选择日期和时段");
        if (!slots(b).contains(slot)) throw new BizException("时段不可预约：" + slot);
        LocalDateTime[] r = range(date, slot);
        LocalDateTime now = LocalDateTime.now();
        if (!r[1].isAfter(now.plusMinutes(30))) throw new BizException("该时段已结束或即将结束");
        long maxDays = configService.getLong("gd.booking.maxDays", 7);
        if (!admin && date.isAfter(LocalDate.now().plusDays(maxDays))) throw new BizException("最多可预约 " + maxDays + " 天内的时段");
        GdBaseTable t = tableMapper.selectOne(new LambdaQueryWrapper<GdBaseTable>().eq(GdBaseTable::getId, tableId).last("for update"));
        if (t == null || !t.getBaseId().equals(baseId) || !Integer.valueOf(0).equals(t.getStatus())) throw new BizException("牌桌不可用");
        if (bookingMapper.selectCount(new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getTableId, tableId).eq(GdTableBooking::getBookDate, date)
                .eq(GdTableBooking::getSlot, slot).in(GdTableBooking::getStatus, BOOKED, CHECKED_IN)) > 0) throw new BizException("手慢了，该时段已被预约");
        if (memberId == null || memberMapper.selectById(memberId) == null) throw new BizException("请选择预约会员");
        if (bookingMapper.selectCount(new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getMemberId, memberId).eq(GdTableBooking::getBookDate, date)
                .eq(GdTableBooking::getSlot, slot).eq(GdTableBooking::getStatus, BOOKED)) > 0) throw new BizException("该会员在此时段已有预约");
        long maxActive = configService.getLong("gd.booking.maxActive", 3);
        if (!admin && matchId == null && bookingMapper.selectCount(new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getMemberId, memberId)
                .eq(GdTableBooking::getStatus, BOOKED).gt(GdTableBooking::getEndTime, now)) >= maxActive) throw new BizException("最多同时保留 " + maxActive + " 个未使用的预约");
        GdTableBooking k = new GdTableBooking();
        k.setBookingNo("B" + now.format(NO) + String.format("%03d", RND.nextInt(1000)));
        k.setBaseId(baseId); k.setTableId(tableId); k.setMemberId(memberId); k.setMatchId(matchId);
        k.setBookDate(date); k.setSlot(slot); k.setStartTime(r[0]); k.setEndTime(r[1]);
        k.setPeople(people == null || people <= 0 ? (t.getCapacity() == null ? 4 : t.getCapacity()) : people);
        k.setPhone(memberMapper.selectById(memberId).getPhone()); k.setStatus(BOOKED); k.setRemark(remark);
        bookingMapper.insert(k);
        notifyService.send(memberId, NotifyService.TYPE_VERIFY, "牌桌预约成功",
                b.getName() + "「" + t.getTableName() + "」" + date.format(MD) + " " + slot + "，到店后在“我的 → 核销码”出示给店员即可签到。", k.getId(), true);
        return k;
    }

    @Transactional(rollbackFor = Exception.class)
    public void cancel(Long id, Long memberId, String reason) {
        GdTableBooking k = bookingMapper.selectById(id);
        if (k == null) throw new BizException("预约不存在");
        if (memberId != null && !memberId.equals(k.getMemberId())) throw new BizException(403, "只能取消自己的预约");
        if (k.getStatus() != BOOKED) throw new BizException("当前状态不可取消");
        if (memberId != null && !k.getStartTime().isAfter(LocalDateTime.now())) throw new BizException("时段已开始，无法取消，请联系基地");
        bookingMapper.update(null, new LambdaUpdateWrapper<GdTableBooking>().eq(GdTableBooking::getId, id)
                .set(GdTableBooking::getStatus, CANCELED).set(GdTableBooking::getCancelReason, reason == null || reason.isBlank() ? (memberId == null ? "后台取消" : "用户取消") : reason));
        if (memberId == null) notifyService.send(k.getMemberId(), NotifyService.TYPE_VERIFY, "牌桌预约已取消",
                "您 " + k.getBookDate().format(MD) + " " + k.getSlot() + " 的牌桌预约已被基地取消" + (reason == null || reason.isBlank() ? "" : "：" + reason), k.getId(), false);
    }

    public GdTableBooking matchBooking(Long matchId) {
        return bookingMapper.selectOne(new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getMatchId, matchId)
                .in(GdTableBooking::getStatus, BOOKED, CHECKED_IN).orderByDesc(GdTableBooking::getId).last("limit 1"));
    }

    /** 约局满员后由发起人一键锁桌：自动匹配开局时间所在时段的空闲牌桌 */
    @Transactional(rollbackFor = Exception.class)
    public GdTableBooking lockForMatch(Long matchId, Long creatorId, Long tableId) {
        GdMatch m = matchMapper.selectById(matchId);
        if (m == null) throw new BizException("约局不存在");
        if (creatorId != null && !creatorId.equals(m.getCreatorId())) throw new BizException(403, "只有发起人可以锁桌");
        if (m.getStatus() != MatchBizService.FULL) throw new BizException("约局满员后才能一键锁桌");
        if (matchBooking(matchId) != null) throw new BizException("该约局已锁定牌桌");
        GdBase b = base(m.getBaseId());
        LocalDate d = m.getStartTime().toLocalDate();
        String slot = null;
        for (String s : slots(b)) {
            LocalDateTime[] r = range(d, s);
            if (!m.getStartTime().isBefore(r[0]) && m.getStartTime().isBefore(r[1])) { slot = s; break; }
        }
        if (slot == null) throw new BizException("开局时间不在基地可预约时段（" + String.join("、", slots(b)) + "）内，请联系基地");
        if (tableId == null) {
            final String fs = slot;
            Set<Long> busy = new HashSet<>();
            bookingMapper.selectList(new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getBaseId, b.getId()).eq(GdTableBooking::getBookDate, d)
                    .eq(GdTableBooking::getSlot, fs).in(GdTableBooking::getStatus, BOOKED, CHECKED_IN)).forEach(x -> busy.add(x.getTableId()));
            int need = Math.min(m.getJoinedCount() == null ? 4 : m.getJoinedCount(), 4);
            tableId = tableMapper.selectList(new LambdaQueryWrapper<GdBaseTable>().eq(GdBaseTable::getBaseId, b.getId()).eq(GdBaseTable::getStatus, 0)
                            .orderByAsc(GdBaseTable::getTableType).orderByAsc(GdBaseTable::getSort).orderByAsc(GdBaseTable::getId))
                    .stream().filter(t -> !busy.contains(t.getId()) && (t.getCapacity() == null || t.getCapacity() >= need)).map(GdBaseTable::getId).findFirst()
                    .orElseThrow(() -> new BizException("该时段（" + fs + "）基地牌桌已约满，请联系基地"));
        }
        GdTableBooking k = book(m.getCreatorId(), b.getId(), tableId, d, slot, matchId, m.getJoinedCount(), "约局【" + m.getTitle() + "】一键锁桌", true);
        GdBaseTable t = tableMapper.selectById(tableId);
        for (Long mid : matchBizService.players(matchId)) {
            if (mid.equals(m.getCreatorId())) continue;
            notifyService.send(mid, NotifyService.TYPE_MATCH_FULL, "约局已锁桌", "【" + m.getTitle() + "】已锁定 " + b.getName() + "「" + t.getTableName() + "」" + slot + "，请准时到场。", matchId, false);
        }
        return k;
    }

    /** 会员今日在该基地待签到的预约 */
    public List<GdTableBooking> todayOf(Long memberId, Long baseId) {
        List<GdTableBooking> l = bookingMapper.selectList(new LambdaQueryWrapper<GdTableBooking>().eq(GdTableBooking::getMemberId, memberId).eq(GdTableBooking::getBaseId, baseId)
                .eq(GdTableBooking::getBookDate, LocalDate.now()).eq(GdTableBooking::getStatus, BOOKED).orderByAsc(GdTableBooking::getStartTime));
        fillTable(l);
        return l;
    }

    public void fillTable(List<GdTableBooking> l) {
        Set<Long> ids = new HashSet<>();
        l.forEach(x -> ids.add(x.getTableId()));
        if (ids.isEmpty()) return;
        Map<Long, String> n = new HashMap<>();
        tableMapper.selectBatchIds(ids).forEach(t -> n.put(t.getId(), t.getTableName()));
        l.forEach(x -> x.setTableName(n.get(x.getTableId())));
    }

    /** 到店签到（核销码校验后调用） */
    @Transactional(rollbackFor = Exception.class)
    public GdTableBooking checkIn(Long bookingId, Long memberId, Long baseId, Long verifyRecordId, String operator) {
        GdTableBooking k = bookingMapper.selectById(bookingId);
        if (k == null) throw new BizException("预约不存在");
        if (memberId != null && !memberId.equals(k.getMemberId())) throw new BizException("预约与核销码不匹配");
        if (baseId != null && !baseId.equals(k.getBaseId())) throw new BizException("该预约不属于本基地");
        if (k.getStatus() != BOOKED) throw new BizException("该预约已签到或已失效");
        if (!k.getBookDate().equals(LocalDate.now())) throw new BizException("只能签到当天的预约");
        k.setStatus(CHECKED_IN); k.setCheckinTime(LocalDateTime.now()); k.setCheckinBy(operator); k.setVerifyRecordId(verifyRecordId);
        bookingMapper.updateById(k);
        return k;
    }

    /** 过期未到店 */
    public int expire() {
        return bookingMapper.update(null, new LambdaUpdateWrapper<GdTableBooking>().eq(GdTableBooking::getStatus, BOOKED)
                .lt(GdTableBooking::getEndTime, LocalDateTime.now()).set(GdTableBooking::getStatus, EXPIRED));
    }
}
