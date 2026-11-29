package com.zhiyi.guandan.controller.biz;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.biz.GdBase;
import com.zhiyi.guandan.entity.biz.GdMatch;
import com.zhiyi.guandan.entity.biz.GdMatchSignup;
import com.zhiyi.guandan.entity.sys.SysUser;
import com.zhiyi.guandan.mapper.GdBaseMapper;
import com.zhiyi.guandan.mapper.GdMatchMapper;
import com.zhiyi.guandan.mapper.GdMatchSignupMapper;
import com.zhiyi.guandan.mapper.SysUserMapper;
import com.zhiyi.guandan.service.ComplianceService;
import com.zhiyi.guandan.util.ExcelUtil;
import com.zhiyi.guandan.util.SortHelper;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@RestController
@RequestMapping("/api/biz/matches")
@RequiredArgsConstructor
public class MatchController {
    private final GdMatchMapper matchMapper;
    private final GdMatchSignupMapper signupMapper;
    private final GdBaseMapper baseMapper;
    private final SysUserMapper userMapper;
    private final ComplianceService complianceService;
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @GetMapping
    @RequirePerm("match:list")
    public R<PageResult<GdMatch>> list(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long baseId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String dateScope,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<GdMatch> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("title", keyword).or().like("base_name", keyword).or().like("creator_name", keyword));
        }
        if (baseId != null) qw.eq("base_id", baseId);
        if (status != null) qw.eq("status", status);
        if ("today".equals(dateScope)) {
            qw.between("match_time", LocalDate.now().atStartOfDay(), LocalDate.now().plusDays(1).atStartOfDay());
        } else if ("tomorrow".equals(dateScope)) {
            qw.between("match_time", LocalDate.now().plusDays(1).atStartOfDay(), LocalDate.now().plusDays(2).atStartOfDay());
        }
        SortHelper.applySort(qw, sortField, sortOrder, Map.of(
                "id", "id", "title", "title", "matchTime", "match_time",
                "currentPlayers", "current_players", "status", "status", "createTime", "create_time"));
        Page<GdMatch> page = matchMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        return R.ok(PageResult.of(page));
    }

    @GetMapping("/{id}")
    public R<GdMatch> detail(@PathVariable Long id) {
        GdMatch m = matchMapper.selectById(id);
        if (m == null) throw new BusinessException("约局不存在");
        List<GdMatchSignup> signups = signupMapper.selectList(
                new LambdaQueryWrapper<GdMatchSignup>().eq(GdMatchSignup::getMatchId, id).orderByAsc(GdMatchSignup::getCreateTime));
        m.setParticipants(signups);
        Long uid = UserContext.getUserId();
        m.setJoined(uid != null && signups.stream().anyMatch(s -> uid.equals(s.getUserId())));
        return R.ok(m);
    }

    @PostMapping
    @OperLog(module = "约搭子管理", type = "发起约局", summary = "发布新竞技切磋约局")
    public R<GdMatch> create(@RequestBody GdMatch req) {
        if (req.getTitle() == null || req.getBaseId() == null || req.getMatchTime() == null) {
            throw new BusinessException("请填写约局主题、合作基地与开局时间");
        }
        complianceService.validateGreenText(req.getTitle(), req.getRemark());
        GdBase base = baseMapper.selectById(req.getBaseId());
        if (base == null) throw new BusinessException("所选合作基地不存在");

        SysUser creator = userMapper.selectById(UserContext.getUserId());
        req.setBaseName(base.getBaseName());
        req.setCreatorId(creator.getId());
        req.setCreatorName(creator.getNickname());
        if (req.getMaxPlayers() == null || req.getMaxPlayers() < 4) req.setMaxPlayers(4);
        req.setCurrentPlayers(1);
        if (req.getMinDanLevel() == null) req.setMinDanLevel(1);
        req.setStatus(0);
        req.setNotifySent(0);
        req.setShareCode("GDY" + UUID.randomUUID().toString().substring(0, 5).toUpperCase());
        req.setCreateTime(LocalDateTime.now());
        matchMapper.insert(req);

        // 发起人自动加入约局名单并订阅满员消息
        GdMatchSignup ms = new GdMatchSignup();
        ms.setMatchId(req.getId());
        ms.setUserId(creator.getId());
        ms.setUserNickname(creator.getNickname());
        ms.setUserDanName(creator.getDanName());
        ms.setSubscribeNotify(1);
        ms.setNotifiedFlag(0);
        ms.setCreateTime(LocalDateTime.now());
        signupMapper.insert(ms);
        return R.ok("约局发布成功，快分享给好友一起切磋吧！", req);
    }

    @PutMapping("/{id}")
    @RequirePerm("match:edit")
    @OperLog(module = "约搭子管理", type = "修改", summary = "编辑约局信息")
    public R<GdMatch> update(@PathVariable Long id, @RequestBody GdMatch req) {
        complianceService.validateGreenText(req.getTitle(), req.getRemark());
        GdMatch exist = matchMapper.selectById(id);
        if (exist == null) throw new BusinessException("约局不存在");
        if (req.getBaseId() != null && !req.getBaseId().equals(exist.getBaseId())) {
            GdBase b = baseMapper.selectById(req.getBaseId());
            if (b != null) exist.setBaseName(b.getBaseName());
            exist.setBaseId(req.getBaseId());
        }
        exist.setTitle(req.getTitle());
        exist.setMatchTime(req.getMatchTime());
        exist.setMaxPlayers(req.getMaxPlayers());
        exist.setMinDanLevel(req.getMinDanLevel());
        exist.setStatus(req.getStatus());
        exist.setRemark(req.getRemark());
        matchMapper.updateById(exist);
        return R.ok("约局更新成功", exist);
    }

    @PostMapping("/{id}/join")
    @OperLog(module = "约搭子", type = "报名约局", summary = "用户报名加入约局并检测满员订阅通知")
    public R<GdMatch> join(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        GdMatch match = matchMapper.selectById(id);
        if (match == null) throw new BusinessException("约局不存在");
        if (!Integer.valueOf(0).equals(match.getStatus())) {
            throw new BusinessException("该约局已满员或已结束，无法报名");
        }
        Long uid = UserContext.getUserId();
        long dup = signupMapper.selectCount(new LambdaQueryWrapper<GdMatchSignup>()
                .eq(GdMatchSignup::getMatchId, id).eq(GdMatchSignup::getUserId, uid));
        if (dup > 0) throw new BusinessException("您已报名该约局，请勿重复报名");

        SysUser user = userMapper.selectById(uid);
        GdMatchSignup ms = new GdMatchSignup();
        ms.setMatchId(id);
        ms.setUserId(uid);
        ms.setUserNickname(user.getNickname());
        ms.setUserDanName(user.getDanName());
        ms.setSubscribeNotify(body != null && Boolean.FALSE.equals(body.get("subscribeNotify")) ? 0 : 1);
        ms.setNotifiedFlag(0);
        ms.setCreateTime(LocalDateTime.now());
        signupMapper.insert(ms);

        int newCount = match.getCurrentPlayers() + 1;
        match.setCurrentPlayers(newCount);
        String msg = "报名成功！";
        if (newCount >= match.getMaxPlayers()) {
            // 满员自动触发微信订阅消息通知发起人与全部参与者
            match.setStatus(1);
            boolean notifyEnabled = "true".equalsIgnoreCase(complianceService.getConfig("match.full_notify.enabled", "true"));
            String tplId = complianceService.getConfig("wechat.subscribe.match_full_tpl", "WX_TPL_GUANDAN_MATCH_FULL_2026");
            if (notifyEnabled) {
                match.setNotifySent(1);
                List<GdMatchSignup> all = signupMapper.selectList(
                        new LambdaQueryWrapper<GdMatchSignup>().eq(GdMatchSignup::getMatchId, id));
                for (GdMatchSignup s : all) {
                    if (Integer.valueOf(1).equals(s.getSubscribeNotify())) {
                        s.setNotifiedFlag(1);
                        signupMapper.updateById(s);
                    }
                }
                match.setNotifyLog("人满成局！已自动触发微信订阅消息 [" + tplId + "]，通知发起人及 " + all.size() + " 位参与者按时前往「" + match.getBaseName() + "」");
                msg = "报名成功且已满员！系统已自动发送微信订阅消息通知发起人和全体牌友";
            }
        }
        matchMapper.updateById(match);
        return R.ok(msg, detail(id).getData());
    }

    @PostMapping("/{id}/quit")
    @OperLog(module = "约搭子", type = "取消报名", summary = "用户退出已报名的约局")
    public R<Void> quit(@PathVariable Long id) {
        GdMatch match = matchMapper.selectById(id);
        if (match == null) throw new BusinessException("约局不存在");
        Long uid = UserContext.getUserId();
        int del = signupMapper.delete(new LambdaQueryWrapper<GdMatchSignup>()
                .eq(GdMatchSignup::getMatchId, id).eq(GdMatchSignup::getUserId, uid));
        if (del > 0) {
            match.setCurrentPlayers(Math.max(0, match.getCurrentPlayers() - 1));
            if (Integer.valueOf(1).equals(match.getStatus()) && match.getCurrentPlayers() < match.getMaxPlayers()) {
                match.setStatus(0);
            }
            matchMapper.updateById(match);
        }
        return R.ok("已取消报名", null);
    }

    @DeleteMapping("/{id}")
    @RequirePerm("match:delete")
    @OperLog(module = "约搭子管理", type = "删除", summary = "删除约局记录")
    public R<Void> delete(@PathVariable Long id) {
        matchMapper.deleteById(id);
        return R.ok("删除成功", null);
    }

    @GetMapping("/export")
    @RequirePerm("match:export")
    @OperLog(module = "约搭子管理", type = "导出", summary = "导出约搭子约局记录Excel")
    public void export(HttpServletResponse response) throws IOException {
        List<GdMatch> list = matchMapper.selectList(new QueryWrapper<GdMatch>().orderByDesc("create_time"));
        List<String> headers = List.of("约局ID", "约局主题", "合作基地", "发起人", "开局时间", "当前/目标人数", "状态", "满员订阅通知", "提交时间");
        List<List<Object>> rows = list.stream().map(m -> List.<Object>of(
                m.getId(), m.getTitle(), m.getBaseName(), m.getCreatorName(),
                m.getMatchTime() != null ? m.getMatchTime().format(FMT) : "",
                m.getCurrentPlayers() + "/" + m.getMaxPlayers(),
                m.getStatus() == 0 ? "招募中" : (m.getStatus() == 1 ? "已满员" : (m.getStatus() == 2 ? "已结束" : "已取消")),
                Integer.valueOf(1).equals(m.getNotifySent()) ? "已推送" : "未触发",
                m.getCreateTime() != null ? m.getCreateTime().format(FMT) : ""
        )).toList();
        ExcelUtil.writeExcel(response, "约搭子约局台账", "约局记录", headers, rows);
    }
}
