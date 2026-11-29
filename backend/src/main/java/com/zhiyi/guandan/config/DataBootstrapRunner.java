package com.zhiyi.guandan.config;

import cn.hutool.crypto.digest.BCrypt;
import com.zhiyi.guandan.entity.biz.*;
import com.zhiyi.guandan.entity.sys.*;
import com.zhiyi.guandan.mapper.*;
import com.zhiyi.guandan.service.JobSchedulerService;
import com.zhiyi.guandan.util.DanUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/**
 * 首次启动自动初始化全量权限树、演示业务数据与定时任务（支持 MySQL 8 与本地 H2 幂等运行）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataBootstrapRunner implements CommandLineRunner {
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysDictTypeMapper dictTypeMapper;
    private final SysDictDataMapper dictDataMapper;
    private final SysConfigMapper configMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final SysOperLogMapper operLogMapper;
    private final SysErrorLogMapper errorLogMapper;
    private final SysJobMapper jobMapper;
    private final SysJobLogMapper jobLogMapper;
    private final SysServiceMonitorMapper monitorMapper;
    private final GdBaseMapper baseMapper;
    private final GdBaseApplyMapper baseApplyMapper;
    private final GdMatchMapper matchMapper;
    private final GdMatchSignupMapper matchSignupMapper;
    private final GdMemberOrderMapper memberOrderMapper;
    private final GdMemberBaseQuotaMapper quotaMapper;
    private final GdVerifyRecordMapper verifyRecordMapper;
    private final GdTournamentMapper tournamentMapper;
    private final GdTournamentSignupMapper tournamentSignupMapper;
    private final GdCourseMapper courseMapper;
    private final GdCourseSignupMapper courseSignupMapper;
    private final GdScoreRecordMapper scoreRecordMapper;
    private final GdBannerMapper bannerMapper;
    private final GdCouponMapper couponMapper;
    private final GdInviteRecordMapper inviteRecordMapper;
    private final JobSchedulerService jobSchedulerService;

    @Override
    public void run(String... args) {
        if (userMapper.selectCount(null) == 0) {
            log.info("正在初始化智弈掼蛋竞技平台演示数据与严格二级权限树...");
            initRolesAndMenus();
            initDictsAndConfigs();
            List<SysUser> users = initUsers();
            List<GdBase> bases = initBasesAndApplies(users);
            initMatches(users, bases);
            initMembersAndVerify(users, bases);
            initTournamentsCoursesScores(users, bases);
            initMarketing(users);
            initLogsAndJobsAndMonitor();
            log.info("智弈掼蛋竞技平台初始化完成！超级管理员: admin / admin123");
        }
        jobSchedulerService.loadAllActiveJobs();
    }

    private void initRolesAndMenus() {
        SysRole rAdmin = addRole("SUPER_ADMIN", "超级管理员", "拥有系统全部管理、日志清空、参数配置、任务调度及服务自愈权限", 1);
        SysRole rOp = addRole("OPERATOR", "平台运营专员", "负责合作基地审核、约局监管、会员订单、赛事课程及营销裂变运营", 2);
        SysRole rOwner = addRole("BASE_OWNER", "合作基地馆长", "负责所属基地维护、约局查看与基地次卡扫码核销扣次", 3);
        addRole("PLAYER", "普通竞技会员", "移动端H5/小程序竞技选手，支持约搭子、赛事课程、会员次卡与邀请裂变", 4);

        List<Long> allMenuIds = new ArrayList<>();
        List<Long> opMenuIds = new ArrayList<>();
        List<Long> ownerMenuIds = new ArrayList<>();

        // 一级目录1：运营总览（不可选中）
        Long d1 = addMenu(0L, "运营总览", "D", null, null, null, "Odometer", 1, allMenuIds);
        Long mDash = addMenu(d1, "数据工作台", "M", "/dashboard", "DashboardView", "dashboard:view", "DataAnalysis", 1, allMenuIds);
        opMenuIds.addAll(List.of(d1, mDash));
        ownerMenuIds.addAll(List.of(d1, mDash));

        // 一级目录2：基地运营（不可选中）
        Long d2 = addMenu(0L, "基地运营", "D", null, null, null, "OfficeBuilding", 2, allMenuIds);
        Long mBase = addMenu(d2, "合作基地管理", "M", "/bases", "BaseManageView", "base:list", "Location", 1, allMenuIds);
        addButtons(mBase, new String[][]{
                {"新增基地", "base:add"}, {"编辑基地", "base:edit"}, {"删除基地", "base:delete"},
                {"导入基地", "base:import"}, {"导出基地", "base:export"}
        }, allMenuIds, opMenuIds);
        Long mApply = addMenu(d2, "基地入驻审核", "M", "/base-applies", "BaseApplyView", "base:apply:list", "Checked", 2, allMenuIds);
        addButtons(mApply, new String[][]{
                {"审核基地", "base:apply:audit"}, {"删除申请", "base:apply:delete"}, {"导出申请", "base:apply:export"}
        }, allMenuIds, opMenuIds);
        opMenuIds.addAll(List.of(d2, mBase, mApply));
        ownerMenuIds.addAll(List.of(d2, mBase));

        // 一级目录3：社交约局（不可选中）
        Long d3 = addMenu(0L, "社交约局", "D", null, null, null, "UserFilled", 3, allMenuIds);
        Long mMatch = addMenu(d3, "约搭子大厅管理", "M", "/matches", "MatchManageView", "match:list", "Connection", 1, allMenuIds);
        addButtons(mMatch, new String[][]{
                {"新增约局", "match:add"}, {"编辑约局", "match:edit"}, {"删除约局", "match:delete"}, {"导出约局", "match:export"}
        }, allMenuIds, opMenuIds);
        opMenuIds.addAll(List.of(d3, mMatch));
        ownerMenuIds.addAll(List.of(d3, mMatch));

        // 一级目录4：会员订单（不可选中）
        Long d4 = addMenu(0L, "会员订单", "D", null, null, null, "CreditCard", 4, allMenuIds);
        Long mQuota = addMenu(d4, "会员与基地次卡", "M", "/member-quotas", "MemberQuotaView", "member:card:list", "Postcard", 1, allMenuIds);
        addButtons(mQuota, new String[][]{
                {"调整次卡余额", "member:card:edit"}, {"导出次卡台账", "member:card:export"}
        }, allMenuIds, opMenuIds);
        Long mOrder = addMenu(d4, "会员充值订单", "M", "/member-orders", "MemberOrderView", "member:order:list", "Tickets", 2, allMenuIds);
        addButtons(mOrder, new String[][]{
                {"后台补单", "member:order:add"}, {"编辑订单", "member:order:edit"}, {"删除订单", "member:order:delete"}, {"导出订单", "member:order:export"}
        }, allMenuIds, opMenuIds);
        Long mVerify = addMenu(d4, "基地核销记录", "M", "/verify-records", "VerifyRecordView", "member:verify:list", "Stamp", 3, allMenuIds);
        List<Long> verifyBtns = addButtons(mVerify, new String[][]{
                {"扫码/后台扣次核销", "member:verify:scan"}, {"删除核销记录", "member:verify:delete"}, {"导出核销台账", "member:verify:export"}
        }, allMenuIds, opMenuIds);
        opMenuIds.addAll(List.of(d4, mQuota, mOrder, mVerify));
        ownerMenuIds.addAll(List.of(d4, mQuota, mVerify, verifyBtns.get(0), verifyBtns.get(2)));

        // 一级目录5：赛事课程（不可选中）
        Long d5 = addMenu(0L, "赛事课程", "D", null, null, null, "Trophy", 5, allMenuIds);
        Long mTour = addMenu(d5, "官方赛事管理", "M", "/tournaments", "TournamentManageView", "event:list", "Medal", 1, allMenuIds);
        addButtons(mTour, new String[][]{
                {"发布赛事", "event:add"}, {"编辑赛事", "event:edit"}, {"删除赛事", "event:delete"}, {"导出赛事", "event:export"}
        }, allMenuIds, opMenuIds);
        Long mCourse = addMenu(d5, "认证课程管理", "M", "/courses", "CourseManageView", "course:list", "Reading", 2, allMenuIds);
        addButtons(mCourse, new String[][]{
                {"发布课程", "course:add"}, {"编辑课程", "course:edit"}, {"删除课程", "course:delete"}, {"导出课程", "course:export"}
        }, allMenuIds, opMenuIds);
        Long mRank = addMenu(d5, "积分与段位管理", "M", "/rankings", "ScoreRankView", "rank:list", "Histogram", 3, allMenuIds);
        addButtons(mRank, new String[][]{
                {"录入积分/调段", "rank:add"}, {"编辑记录", "rank:edit"}, {"删除记录", "rank:delete"},
                {"批量导入成绩", "rank:import"}, {"导出积分流水", "rank:export"}
        }, allMenuIds, opMenuIds);
        opMenuIds.addAll(List.of(d5, mTour, mCourse, mRank));

        // 一级目录6：营销推广（不可选中）
        Long d6 = addMenu(0L, "营销推广", "D", null, null, null, "Present", 6, allMenuIds);
        Long mBanner = addMenu(d6, "首页轮播图管理", "M", "/banners", "BannerManageView", "marketing:banner:list", "Picture", 1, allMenuIds);
        addButtons(mBanner, new String[][]{
                {"新增轮播", "marketing:banner:add"}, {"编辑轮播", "marketing:banner:edit"}, {"删除轮播", "marketing:banner:delete"}
        }, allMenuIds, opMenuIds);
        Long mCoupon = addMenu(d6, "优惠券管理", "M", "/coupons", "CouponManageView", "marketing:coupon:list", "Ticket", 2, allMenuIds);
        addButtons(mCoupon, new String[][]{
                {"发放体验券", "marketing:coupon:add"}, {"编辑券状态", "marketing:coupon:edit"}, {"删除券", "marketing:coupon:delete"}, {"导出券台账", "marketing:coupon:export"}
        }, allMenuIds, opMenuIds);
        Long mInvite = addMenu(d6, "邀请裂变数据", "M", "/invites", "InviteManageView", "marketing:invite:list", "Share", 3, allMenuIds);
        addButtons(mInvite, new String[][]{
                {"删除裂变记录", "marketing:invite:delete"}, {"导出裂变报表", "marketing:invite:export"}
        }, allMenuIds, opMenuIds);
        opMenuIds.addAll(List.of(d6, mBanner, mCoupon, mInvite));

        // 一级目录7：系统管理（不可选中）
        Long d7 = addMenu(0L, "系统管理", "D", null, null, null, "Setting", 7, allMenuIds);
        Long mUser = addMenu(d7, "用户管理", "M", "/sys/users", "SysUserView", "sys:user:list", "User", 1, allMenuIds);
        addButtons(mUser, new String[][]{
                {"新增用户", "sys:user:add"}, {"编辑用户", "sys:user:edit"}, {"删除用户", "sys:user:delete"},
                {"导入用户", "sys:user:import"}, {"导出用户", "sys:user:export"}
        }, allMenuIds, null);
        Long mRole = addMenu(d7, "角色与权限", "M", "/sys/roles", "SysRoleView", "sys:role:list", "Key", 2, allMenuIds);
        addButtons(mRole, new String[][]{
                {"新增角色", "sys:role:add"}, {"编辑角色", "sys:role:edit"}, {"删除角色", "sys:role:delete"}, {"配置页面与按钮权限", "sys:role:perm"}
        }, allMenuIds, null);
        Long mDict = addMenu(d7, "字典管理", "M", "/sys/dicts", "SysDictView", "sys:dict:list", "Collection", 3, allMenuIds);
        addButtons(mDict, new String[][]{
                {"新增字典", "sys:dict:add"}, {"编辑字典", "sys:dict:edit"}, {"删除字典", "sys:dict:delete"}, {"导出字典", "sys:dict:export"}
        }, allMenuIds, null);
        Long mCfg = addMenu(d7, "参数配置", "M", "/sys/configs", "SysConfigView", "sys:config:list", "Tools", 4, allMenuIds);
        addButtons(mCfg, new String[][]{
                {"新增参数", "sys:config:add"}, {"编辑参数", "sys:config:edit"}, {"删除参数", "sys:config:delete"}, {"导出参数", "sys:config:export"}
        }, allMenuIds, null);
        Long mLog = addMenu(d7, "日志管理", "M", "/sys/logs", "SysLogView", "sys:log:list", "Document", 5, allMenuIds);
        addButtons(mLog, new String[][]{
                {"一键清空日志", "sys:log:clear"}, {"导出日志", "sys:log:export"}
        }, allMenuIds, null);
        Long mJob = addMenu(d7, "定时任务与监控", "M", "/sys/jobs", "SysJobMonitorView", "sys:job:list", "Monitor", 6, allMenuIds);
        addButtons(mJob, new String[][]{
                {"新增任务", "sys:job:add"}, {"编辑/启停任务", "sys:job:edit"}, {"删除任务", "sys:job:delete"},
                {"立即执行任务", "sys:job:run"}, {"清空任务日志", "sys:job:log:clear"},
                {"查看服务监控", "sys:monitor:view"}, {"自动恢复与演练", "sys:monitor:recover"}
        }, allMenuIds, null);

        bindRoleMenus(rAdmin.getId(), allMenuIds);
        bindRoleMenus(rOp.getId(), opMenuIds);
        bindRoleMenus(rOwner.getId(), ownerMenuIds);
    }

    private SysRole addRole(String code, String name, String desc, int sort) {
        SysRole r = new SysRole();
        r.setRoleCode(code);
        r.setRoleName(name);
        r.setDescription(desc);
        r.setSortOrder(sort);
        r.setStatus(1);
        r.setCreateTime(LocalDateTime.now().minusDays(30 - sort));
        r.setUpdateTime(r.getCreateTime());
        roleMapper.insert(r);
        return r;
    }

    private Long addMenu(Long parentId, String name, String type, String path, String comp, String perm, String icon, int sort, List<Long> collector) {
        SysMenu m = new SysMenu();
        m.setParentId(parentId);
        m.setMenuName(name);
        m.setMenuType(type);
        m.setPath(path);
        m.setComponent(comp);
        m.setPermCode(perm);
        m.setIcon(icon);
        m.setSortOrder(sort);
        m.setVisible(1);
        m.setStatus(1);
        m.setCreateTime(LocalDateTime.now());
        menuMapper.insert(m);
        collector.add(m.getId());
        return m.getId();
    }

    private List<Long> addButtons(Long parentId, String[][] defs, List<Long> all, List<Long> op) {
        List<Long> ids = new ArrayList<>();
        int idx = 1;
        for (String[] def : defs) {
            Long id = addMenu(parentId, def[0], "B", null, null, def[1], null, idx++, all);
            ids.add(id);
            if (op != null) op.add(id);
        }
        return ids;
    }

    private void bindRoleMenus(Long roleId, List<Long> menuIds) {
        for (Long mid : new LinkedHashSet<>(menuIds)) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(mid);
            roleMenuMapper.insert(rm);
        }
    }

    private void initDictsAndConfigs() {
        String[][] dicts = {
                {"竞技段位体系", "gd_dan_level", "官方绿码竞技段位等级"},
                {"会员卡类型", "gd_member_card", "211竞技季卡与985畅打年卡"},
                {"基地审核状态", "gd_audit_status", "合作基地入驻申请审核状态"},
                {"约局招募状态", "gd_match_status", "约搭子大厅招募流转状态"},
                {"核销扣次方式", "gd_verify_type", "基地老板扫码核销或后台扣次"},
                {"认证课程分类", "gd_course_category", "官方认证掼蛋培训课程类别"},
                {"赛事运行状态", "gd_tournament_status", "官方赛程状态"},
                {"通用启停状态", "sys_normal_disable", "正常/停用状态"},
                {"日志异常级别", "sys_error_severity", "异常监控严重级别"},
                {"轮播跳转目标", "gd_banner_target", "首页轮播图关联业务类型"}
        };
        for (int i = 0; i < dicts.length; i++) {
            SysDictType dt = new SysDictType();
            dt.setDictName(dicts[i][0]);
            dt.setDictType(dicts[i][1]);
            dt.setRemark(dicts[i][2]);
            dt.setStatus(1);
            dt.setCreateTime(LocalDateTime.now().minusDays(20 - i));
            dt.setUpdateTime(dt.getCreateTime());
            dictTypeMapper.insert(dt);
        }
        for (int lv = 1; lv <= 10; lv++) {
            addDictData("gd_dan_level", DanUtil.getDanName(lv), String.valueOf(lv), lv >= 7 ? "warning" : (lv >= 5 ? "success" : "primary"), lv);
        }
        addDictData("gd_member_card", "普通选手", "NONE", "info", 1);
        addDictData("gd_member_card", "211元竞技季卡", "CARD_211", "primary", 2);
        addDictData("gd_member_card", "985元畅打年卡", "CARD_985", "warning", 3);
        addDictData("gd_audit_status", "待审核", "0", "warning", 1);
        addDictData("gd_audit_status", "已通过", "1", "success", 2);
        addDictData("gd_audit_status", "已驳回", "2", "danger", 3);
        addDictData("gd_match_status", "招募中", "0", "primary", 1);
        addDictData("gd_match_status", "已满员", "1", "success", 2);
        addDictData("gd_match_status", "已结束", "2", "info", 3);
        addDictData("gd_match_status", "已取消", "3", "danger", 4);
        addDictData("gd_verify_type", "基地扫码核销", "SCAN", "success", 1);
        addDictData("gd_verify_type", "后台手动扣次", "ADMIN", "warning", 2);
        addDictData("gd_course_category", "入门筑基", "入门筑基", "info", 1);
        addDictData("gd_course_category", "进阶实训", "进阶实训", "primary", 2);
        addDictData("gd_course_category", "裁判认证", "裁判认证", "warning", 3);
        addDictData("gd_course_category", "大师讲堂", "大师讲堂", "success", 4);
        addDictData("sys_normal_disable", "正常", "1", "success", 1);
        addDictData("sys_normal_disable", "停用", "0", "danger", 2);

        String[][] cfgs = {
                {"平台官方名称", "site.name", "智弈掼蛋竞技平台", "SYSTEM", "展示在PC后台与Apple风格移动端H5的品牌名称"},
                {"合规敏感词拦截开关", "compliance.word_filter.enabled", "true", "COMPLIANCE", "严格遵循微信绿色智力竞技合规要求，拦截涉赌提现词汇"},
                {"合规禁用敏感词库", "compliance.forbidden_words", "赌博,提现,下注,筹码,彩金,返现,抽水,赢钱,赌资,房卡交易", "COMPLIANCE", "逗号分隔，提交约局、基地、赛事文案时实时校验"},
                {"图形验证码有效期(秒)", "auth.captcha.expire_seconds", "300", "SECURITY", "4位纯数字图形验证码在Redis中的失效秒数"},
                {"登录态缓存天数", "auth.remember_login.days", "30", "SECURITY", "登录勾选“保持登录状态”时的Token缓存时长"},
                {"密码记忆有效天数", "auth.remember_password.days", "30", "SECURITY", "登录页勾选“保存密码”时的本地安全记忆期限"},
                {"211元季卡单基地默认次数", "member.card211.base_times", "5", "MEMBER", "开通211元卡后，各合作基地默认配发免费体验次数"},
                {"985元畅打年卡单基地默认次数", "member.card985.base_times", "12", "MEMBER", "开通985元卡后，各合作基地默认配发免费体验次数"},
                {"邀请裂变免费券有效期(天)", "marketing.invite.coupon_days", "30", "MARKETING", "好友通过邀请链接注册后双方所获免费券有效天数"},
                {"约局满员微信订阅通知开关", "match.full_notify.enabled", "true", "SOCIAL", "人满后自动调用微信订阅消息模板通知发起人和全体参与者"},
                {"定时磁盘清理保留天数", "sys.disk.retain_days", "7", "MONITOR", "定时清理磁盘任务自动清理超期临时导出与缓存文件"},
                {"服务监控自动启动恢复开关", "sys.monitor.auto_recover", "true", "MONITOR", "健康巡检发现服务停止/异常时自动触发拉起恢复流程"},
                {"微信满员通知模板ID", "wechat.subscribe.match_full_tpl", "WX_TPL_GUANDAN_MATCH_FULL_2026", "WECHAT", "微信小程序满员订阅消息官方模板ID"},
                {"每页默认展示条数", "ui.table.default_page_size", "10", "SYSTEM", "PC管理端列表统一默认分页条数"}
        };
        for (int i = 0; i < cfgs.length; i++) {
            SysConfig c = new SysConfig();
            c.setConfigName(cfgs[i][0]);
            c.setConfigKey(cfgs[i][1]);
            c.setConfigValue(cfgs[i][2]);
            c.setConfigGroup(cfgs[i][3]);
            c.setBuiltIn(1);
            c.setRemark(cfgs[i][4]);
            c.setCreateTime(LocalDateTime.now().minusHours(cfgs.length - i));
            c.setUpdateTime(c.getCreateTime());
            configMapper.insert(c);
        }
    }

    private void addDictData(String type, String label, String val, String css, int sort) {
        SysDictData d = new SysDictData();
        d.setDictType(type);
        d.setDictLabel(label);
        d.setDictValue(val);
        d.setCssClass(css);
        d.setSortOrder(sort);
        d.setStatus(1);
        d.setCreateTime(LocalDateTime.now());
        dictDataMapper.insert(d);
    }

    private List<SysUser> initUsers() {
        List<SysUser> result = new ArrayList<>();
        String adminHash = BCrypt.hashpw("admin123");
        String userHash = BCrypt.hashpw("123456");

        result.add(createSeedUser("admin", adminHash, "系统超级管理员", "13900000001", 9, 2980, "CARD_985", "GDADMIN1", 1L, LocalDateTime.now().minusMinutes(5)));
        result.add(createSeedUser("operator", userHash, "苏婉清(运营专员)", "13900000002", 6, 1780, "CARD_985", "GDOPER02", 2L, LocalDateTime.now().minusMinutes(10)));
        result.add(createSeedUser("baseowner", userHash, "陈馆长(夫子庙基地)", "13900000003", 7, 2150, "CARD_985", "GDOWNER3", 3L, LocalDateTime.now().minusMinutes(15)));

        String[] surnames = {"林", "周", "苏", "陆", "陈", "顾", "沈", "叶", "宋", "江", "许", "温", "程", "傅", "唐", "谢", "韩", "冯", "董", "萧"};
        String[] given = {"致远", "明轩", "清荷", "星河", "弈飞", "景行", "若汐", "知秋", "云深", "慕白", "安澜", "思源", "子墨", "嘉禾", "承泽", "语桐", "怀瑾", "书瑶", "俊逸", "沛霖"};
        Random rnd = new Random(2026);
        for (int i = 1; i <= 108; i++) {
            String uname = String.format("player%02d", i);
            String nick = surnames[(i - 1) % surnames.length] + given[(i * 3) % given.length] + (i > 40 ? i : "");
            int pts = 220 + rnd.nextInt(3150);
            int dan = DanUtil.calcDanByPoints(pts);
            String card = i % 5 == 0 ? "CARD_985" : (i % 3 == 0 ? "CARD_211" : "NONE");
            SysUser u = createSeedUser(
                    uname, userHash, nick,
                    String.format("138%08d", 10000000 + i * 137),
                    dan, pts, card,
                    String.format("GD%06d", 100000 + i),
                    4L,
                    LocalDateTime.now().minusMinutes(20 + i * 35L)
            );
            result.add(u);
        }
        return result;
    }

    private SysUser createSeedUser(String username, String pwdHash, String nickname, String phone,
                                   int dan, int pts, String card, String inviteCode, Long roleId, LocalDateTime ct) {
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(pwdHash);
        u.setNickname(nickname);
        u.setPhone(phone);
        u.setEmail(username + "@zhiyiguandan.cn");
        u.setGender(1);
        u.setDanLevel(dan);
        u.setDanName(DanUtil.getDanName(dan));
        u.setTotalPoints(pts);
        u.setMemberCardType(card);
        if (!"NONE".equals(card)) {
            u.setMemberExpireTime(LocalDateTime.now().plusDays("CARD_985".equals(card) ? 365 : 90));
        }
        u.setInviteCode(inviteCode);
        u.setStatus(1);
        u.setRemark("认证绿色智力竞技选手");
        u.setCreateTime(ct);
        u.setUpdateTime(ct);
        userMapper.insert(u);

        SysUserRole ur = new SysUserRole();
        ur.setUserId(u.getId());
        ur.setRoleId(roleId);
        userRoleMapper.insert(ur);
        return u;
    }

    private List<GdBase> initBasesAndApplies(List<SysUser> users) {
        String[][] defs = {
                {"南京夫子庙智力竞技馆", "南京市", "秦淮区平江府路88号智弈大厦3层", "118.789120", "32.021450", "陈建国", "025-84561201", "24", "09:00-22:30", "南京标杆官方竞技基地，承办多届华东定级赛"},
                {"上海静安掼蛋精英俱乐部", "上海市", "静安区南京西路1266号恒隆东座6楼", "121.453280", "31.228640", "顾文涛", "021-62189902", "18", "10:00-23:00", "海派精致茶弈空间，配专业电子记分与裁判台"},
                {"杭州西湖茶弈竞技基地", "杭州市", "西湖区曙光路120号黄龙文体中心B馆", "120.136910", "30.267310", "沈清韵", "0571-87992301", "16", "09:30-22:00", "宋韵茶席结合标准竞技赛台，环境清幽"},
                {"重庆渝高智弈竞技中心", "重庆市", "渝北区互联网产业园B2栋二层", "106.512340", "29.618920", "周渝生", "023-67891108", "22", "09:00-23:00", "西南地区最大官方认证掼蛋段位考评基地"},
                {"苏州金鸡湖掼蛋学院", "苏州市", "工业园区月光码头6号湖景馆", "120.713420", "31.321080", "陆子谦", "0512-62883309", "14", "10:00-22:00", "专注官方认证培训课程与企业团建赛"},
                {"合肥天鹅湖智力运动馆", "合肥市", "政务区潜山路188号华润大厦4层", "117.224810", "31.819520", "许明远", "0551-63512206", "20", "09:00-22:30", "皖江竞技联盟核心合作基地，交通便捷"},
                {"成都交子公园掼蛋俱乐部", "成都市", "高新区交子大道300号悠方2号楼", "104.069510", "30.581240", "唐婉儿", "028-85129907", "18", "10:00-23:00", "巴蜀茶文化与智力竞技深度融合基地"},
                {"北京朝阳亮马河竞技空间", "北京市", "朝阳区亮马桥路40号燕莎文体中心", "116.462810", "39.949120", "韩正阳", "010-64628812", "16", "09:30-22:30", "华北官方认证裁判与段位积分指定赛场"},
                {"深圳湾科苑智力竞技社", "深圳市", "南山区科苑南路2666号中国华润侧馆", "113.946120", "22.521090", "林景和", "0755-86612290", "15", "10:00-23:00", "大湾区科技精英约搭子热门聚集地"},
                {"武汉东湖楚风掼蛋馆", "武汉市", "武昌区东湖路168号楚天文化园", "114.358910", "30.556120", "程江波", "027-86791123", "16", "09:00-22:00", "华中高校校友联赛官方指定基地"},
                {"无锡太湖蠡园竞技会馆", "无锡市", "滨湖区蠡溪路88号湖滨商业街", "120.251200", "31.542100", "吴伯谦", "0510-85112398", "12", "09:30-22:00", "太湖之畔标准12桌绿色竞技馆"},
                {"常州恐龙园智弈联盟馆", "常州市", "新北区河海东路66号文体广场", "119.998120", "31.823410", "谢文博", "0519-85198811", "14", "09:00-22:00", "苏南高频月赛与公益培训基地"},
                {"扬州瘦西湖雅弈基地", "扬州市", "邗江区平山堂东路28号", "119.419200", "32.416200", "冯子昂", "0514-87339910", "12", "09:00-22:00", "淮扬掼蛋发源地文化传承示范馆"},
                {"淮安里运河掼蛋发源馆", "淮安市", "清江浦区里运河文化长廊9号", "119.021300", "33.591200", "董建平", "0517-83990012", "26", "08:30-22:30", "正宗淮安竞技规程研学与赛事总部基地"},
                {"宁波三江口智弈茶馆", "宁波市", "鄞州区中山东路218号", "121.564100", "29.873200", "叶知微", "0574-87221109", "14", "09:30-22:30", "浙东官方段位认证合作场地"},
                {"广州珠江新城竞技沙龙", "广州市", "天河区花城大道88号高德置地", "113.324800", "23.121900", "宋逸轩", "020-38891204", "16", "10:00-23:00", "岭南现代极简风格智力竞技沙龙"}
        };
        List<GdBase> list = new ArrayList<>();
        for (int i = 0; i < defs.length; i++) {
            String[] d = defs[i];
            GdBase b = new GdBase();
            b.setBaseName(d[0]);
            b.setCity(d[1]);
            b.setAddress(d[2]);
            b.setLongitude(new BigDecimal(d[3]));
            b.setLatitude(new BigDecimal(d[4]));
            b.setContactName(d[5]);
            b.setContactPhone(d[6]);
            b.setTableCount(Integer.parseInt(d[7]));
            b.setOpenHours(d[8]);
            b.setCoverUrl("/images/base-" + ((i % 4) + 1) + ".svg");
            b.setDefaultFreeTimes(6);
            b.setRecommendFlag(i < 8 ? 1 : 0);
            b.setRating(new BigDecimal(i % 3 == 0 ? "5.0" : "4.9"));
            b.setIntro(d[9]);
            b.setStatus(1);
            b.setCreateTime(LocalDateTime.now().minusDays(25 - i));
            b.setUpdateTime(b.getCreateTime());
            baseMapper.insert(b);
            list.add(b);
        }

        // 入驻申请数据（含待审核、已通过、已驳回）
        String[][] applies = {
                {"青岛海风智力竞技俱乐部", "青岛市", "市南区香港中路68号华银大厦5楼", "120.388100", "36.066200", "王海涛", "13688112201", "16", "0", null},
                {"西安曲江大唐弈社", "西安市", "雁塔区曲江池东路99号文创园", "108.978100", "34.205400", "赵文渊", "13688112202", "18", "0", null},
                {"郑州郑东新区智弈中心", "郑州市", "金水区商务内环路18号", "113.732100", "34.772200", "刘振华", "13688112203", "20", "0", null},
                {"长沙橘子洲头茶弈馆", "长沙市", "岳麓区潇湘中路188号", "112.956200", "28.191200", "何思远", "13688112204", "14", "0", null},
                {"天津海河竞技掼蛋馆", "天津市", "和平区解放北路88号", "117.211200", "39.124100", "高志明", "13688112205", "12", "1", "场地资质齐全，符合绿色竞技标准，已核准入驻"},
                {"厦门环岛路海景棋牌茶社", "厦门市", "思明区环岛南路366号", "118.148200", "24.432100", "蔡明杰", "13688112206", "10", "2", "请补充消防安全合格证明并移除宣传图不规范用语后重新提交"}
        };
        for (int i = 0; i < applies.length; i++) {
            String[] a = applies[i];
            GdBaseApply ap = new GdBaseApply();
            SysUser applicant = users.get((i + 3) % users.size());
            ap.setApplyUserId(applicant.getId());
            ap.setApplyUserName(applicant.getNickname());
            ap.setBaseName(a[0]);
            ap.setCity(a[1]);
            ap.setAddress(a[2]);
            ap.setLongitude(new BigDecimal(a[3]));
            ap.setLatitude(new BigDecimal(a[4]));
            ap.setContactName(a[5]);
            ap.setContactPhone(a[6]);
            ap.setTableCount(Integer.parseInt(a[7]));
            ap.setLicenseUrl("/images/base-1.svg");
            ap.setIntro("承诺严格遵守纯绿色智力竞技运营规范，积极承接官方约局与定级赛。");
            ap.setAuditStatus(Integer.parseInt(a[8]));
            ap.setAuditRemark(a[9]);
            if (!"0".equals(a[8])) {
                ap.setAuditBy("admin");
                ap.setAuditTime(LocalDateTime.now().minusHours(i * 5L));
            }
            ap.setCreateTime(LocalDateTime.now().minusHours(2 + i * 6L));
            baseApplyMapper.insert(ap);
        }
        return list;
    }

    private void initMatches(List<SysUser> users, List<GdBase> bases) {
        String[] titles = {
                "今晚黄金档四人对战切磋局", "周末双桌官方积分友谊赛", "午后茶弈轻松交友4人局",
                "高段位计牌配合实战训练局", "新人入门互助教学切磋桌", "城市精英下班后减压竞技局"
        };
        for (int i = 0; i < 28; i++) {
            GdBase b = bases.get(i % bases.size());
            SysUser creator = users.get(3 + (i % 30));
            int maxP = (i % 5 == 0) ? 8 : 4;
            int curP = (i % 3 == 0) ? maxP : Math.min(maxP - 1, 1 + (i % 3));
            int status = (curP >= maxP) ? 1 : 0;

            GdMatch m = new GdMatch();
            m.setTitle(b.getCity().replace("市", "") + " · " + titles[i % titles.length]);
            m.setBaseId(b.getId());
            m.setBaseName(b.getBaseName());
            m.setCreatorId(creator.getId());
            m.setCreatorName(creator.getNickname());
            m.setMatchTime(LocalDateTime.now().plusHours(4 + i * 3L));
            m.setMaxPlayers(maxP);
            m.setCurrentPlayers(curP);
            m.setMinDanLevel(1 + (i % 5));
            m.setRemark("纯绿色智力切磋，以牌会友，文明礼貌，迟到请提前在局内告知。");
            m.setStatus(status);
            m.setNotifySent(status == 1 ? 1 : 0);
            m.setNotifyLog(status == 1 ? "已通过微信订阅消息模板 [WX_TPL_GUANDAN_MATCH_FULL_2026] 成功通知 " + curP + " 位参赛牌友" : null);
            m.setShareCode("GDY" + (10000 + i));
            m.setCreateTime(LocalDateTime.now().minusMinutes(30 + i * 50L));
            matchMapper.insert(m);

            for (int p = 0; p < curP; p++) {
                SysUser participant = users.get(3 + ((i + p) % 40));
                GdMatchSignup ms = new GdMatchSignup();
                ms.setMatchId(m.getId());
                ms.setUserId(participant.getId());
                ms.setUserNickname(participant.getNickname());
                ms.setUserDanName(participant.getDanName());
                ms.setSubscribeNotify(1);
                ms.setNotifiedFlag(status == 1 ? 1 : 0);
                ms.setCreateTime(m.getCreateTime().plusMinutes(p * 10L));
                matchSignupMapper.insert(ms);
            }
        }
    }

    private void initMembersAndVerify(List<SysUser> users, List<GdBase> bases) {
        int orderSeq = 1;
        for (int i = 0; i < 26; i++) {
            SysUser u = users.get(i);
            boolean is985 = "CARD_985".equals(u.getMemberCardType()) || i % 2 == 0;
            String cardType = is985 ? "CARD_985" : "CARD_211";
            int grantTimes = is985 ? 12 : 5;

            GdMemberOrder o = new GdMemberOrder();
            o.setOrderNo(String.format("GD20261129%04d", orderSeq++));
            o.setUserId(u.getId());
            o.setUserNickname(u.getNickname());
            o.setCardType(cardType);
            o.setCardName(is985 ? "985元竞技畅打年卡" : "211元竞技季卡");
            o.setAmount(new BigDecimal(is985 ? "985.00" : "211.00"));
            o.setGrantTimesPerBase(grantTimes);
            o.setPayStatus(1);
            o.setPayChannel(i % 4 == 0 ? "ADMIN_GRANT" : "WECHAT");
            o.setPayTime(LocalDateTime.now().minusHours(i * 4L + 1));
            o.setRemark("会员权益已按合作基地维度自动派发免费体验次数");
            o.setCreateTime(o.getPayTime());
            memberOrderMapper.insert(o);

            // 为前 6 家核心基地生成按基地维度的剩余免费次数
            for (int bIdx = 0; bIdx < 6; bIdx++) {
                GdBase b = bases.get(bIdx);
                int used = (i + bIdx) % 4;
                GdMemberBaseQuota q = new GdMemberBaseQuota();
                q.setUserId(u.getId());
                q.setUserNickname(u.getNickname());
                q.setBaseId(b.getId());
                q.setBaseName(b.getBaseName());
                q.setCardType(cardType);
                q.setTotalTimes(grantTimes);
                q.setUsedTimes(used);
                q.setRemainingTimes(Math.max(1, grantTimes - used));
                q.setExpireTime(LocalDateTime.now().plusDays(is985 ? 365 : 90));
                q.setCreateTime(o.getCreateTime());
                q.setUpdateTime(LocalDateTime.now());
                quotaMapper.insert(q);
            }
        }

        // 核销记录（含扫码核销与后台扣次）
        for (int i = 0; i < 32; i++) {
            SysUser u = users.get(i % 20);
            GdBase b = bases.get(i % 6);
            GdVerifyRecord vr = new GdVerifyRecord();
            vr.setVerifyCode(String.format("HX-%06d", 800001 + i));
            vr.setUserId(u.getId());
            vr.setUserNickname(u.getNickname());
            vr.setBaseId(b.getId());
            vr.setBaseName(b.getBaseName());
            vr.setVerifyTimes(1);
            vr.setBeforeRemaining(8 - (i % 4));
            vr.setAfterRemaining(7 - (i % 4));
            vr.setVerifyType(i % 3 == 0 ? "ADMIN" : "SCAN");
            vr.setOperatorName(i % 3 == 0 ? "admin" : b.getContactName() + "(馆长)");
            vr.setRemark(i % 3 == 0 ? "管理员后台人工扣次核销" : "合作基地老板现场扫码核销1次");
            vr.setCreateTime(LocalDateTime.now().minusMinutes(40 + i * 75L));
            verifyRecordMapper.insert(vr);
        }
    }

    private void initTournamentsCoursesScores(List<SysUser> users, List<GdBase> bases) {
        String[][] tours = {
                {"2026华东城市掼蛋竞技公开赛", "2026冬季公开赛季", "128", "96", "360", "1", "前32名直接晋升官方竞技段位，全程电子计分，纯绿色智力对抗"},
                {"长三角高校校友掼蛋联谊赛", "2026秋季精英赛", "96", "84", "280", "1", "面向高校校友俱乐部选手，采用瑞士移位制四轮积分赛"},
                {"重庆山城智力运动杯掼蛋定级赛", "2026西南定级赛", "64", "58", "240", "1", "重庆官方基地承办，完赛即可获得官方段位积分认证"},
                {"南京夫子庙月度段位晋级赛(11月)", "2026月度积分赛", "64", "64", "200", "2", "高强度单日四轮赛，冠军授予月度荣誉奖杯与300积分"},
                {"淮安发源地非遗文化掼蛋邀请赛", "2026全国邀请赛", "128", "128", "500", "3", "圆满落幕，共诞生12位新晋竞技七段选手"},
                {"上海静安白领午后极速竞技赛", "2026都市快棋赛", "48", "34", "150", "1", "每轮35分钟快节奏配合赛，适合都市竞技爱好者"}
        };
        List<GdTournament> tList = new ArrayList<>();
        for (int i = 0; i < tours.length; i++) {
            String[] t = tours[i];
            GdBase b = bases.get(i % bases.size());
            GdTournament gt = new GdTournament();
            gt.setTitle(t[0]);
            gt.setSeasonName(t[1]);
            gt.setBaseId(b.getId());
            gt.setBaseName(b.getBaseName());
            gt.setCoverUrl("/images/banner-" + ((i % 3) + 1) + ".svg");
            gt.setStartTime(LocalDateTime.now().plusDays(i == 4 ? -7 : (i + 3)));
            gt.setEndTime(gt.getStartTime().plusHours(8));
            gt.setMaxParticipants(Integer.parseInt(t[2]));
            gt.setCurrentParticipants(Integer.parseInt(t[3]));
            gt.setRewardPoints(Integer.parseInt(t[4]));
            gt.setDanPromotionRule("前16名获得官方段位晋升资格，完赛均获参与积分");
            gt.setDescription(t[6]);
            gt.setStatus(Integer.parseInt(t[5]));
            gt.setCreateTime(LocalDateTime.now().minusDays(12 - i));
            tournamentMapper.insert(gt);
            tList.add(gt);

            for (int k = 0; k < 6; k++) {
                SysUser su = users.get(3 + k + i);
                GdTournamentSignup ts = new GdTournamentSignup();
                ts.setTournamentId(gt.getId());
                ts.setUserId(su.getId());
                ts.setUserNickname(su.getNickname());
                ts.setUserDanName(su.getDanName());
                ts.setEarnedPoints(220 - k * 25);
                ts.setRankNo(k + 1);
                ts.setStatus(gt.getStatus() == 3 ? 2 : 1);
                ts.setCreateTime(gt.getCreateTime().plusHours(k + 1));
                tournamentSignupMapper.insert(ts);
            }
        }

        String[][] courses = {
                {"官方认证：掼蛋算牌记牌与出牌逻辑精讲", "进阶实训", "周明轩(特级大师)", "12", "40", "31", "系统拆解残局控牌、搭档信号传递与炸弹时机把握"},
                {"国家二级掼蛋裁判员官方执裁认证班", "裁判认证", "陈建国(国家级裁判长)", "16", "30", "24", "完整讲授竞赛规则、编排软件操作与争议判罚，考核合格发证"},
                {"零基础3小时速通竞技掼蛋规范入门", "入门筑基", "沈清韵(认证教练)", "4", "50", "42", "专为新手设计，掌握级牌逢人配、进贡还贡及核心牌型组合"},
                {"高段位双人默契配合与攻防转换大师课", "大师讲堂", "林致远(竞技九段)", "8", "24", "22", "以真实国赛复盘案例深度剖析主攻/助攻角色动态切换"},
                {"企业工会与园区掼蛋赛事组织实战营", "裁判认证", "顾文涛(资深赛事总监)", "6", "36", "19", "面向合作基地馆长与团建组织者，输出标准化赛程模板"}
        };
        for (int i = 0; i < courses.length; i++) {
            String[] c = courses[i];
            GdBase b = bases.get((i + 1) % bases.size());
            GdCourse gc = new GdCourse();
            gc.setTitle(c[0]);
            gc.setCategory(c[1]);
            gc.setInstructor(c[2]);
            gc.setBaseId(b.getId());
            gc.setBaseName(b.getBaseName());
            gc.setCoverUrl("/images/course-" + ((i % 3) + 1) + ".svg");
            gc.setScheduleTime(LocalDateTime.now().plusDays(2 + i * 2L));
            gc.setLessonHours(Integer.parseInt(c[3]));
            gc.setMaxStudents(Integer.parseInt(c[4]));
            gc.setCurrentStudents(Integer.parseInt(c[5]));
            gc.setSummary(c[6]);
            gc.setStatus(1);
            gc.setCreateTime(LocalDateTime.now().minusDays(10 - i));
            courseMapper.insert(gc);
        }

        // 112条积分与段位变更记录（确保10+页分页快捷入口演示）
        for (int i = 0; i < 112; i++) {
            SysUser u = users.get(i % users.size());
            GdTournament t = tList.get(i % tList.size());
            int delta = 30 + (i % 8) * 20;
            GdScoreRecord sr = new GdScoreRecord();
            sr.setUserId(u.getId());
            sr.setUserNickname(u.getNickname());
            sr.setTournamentId(t.getId());
            sr.setTournamentTitle(t.getTitle());
            sr.setChangePoints(delta);
            sr.setAfterPoints(u.getTotalPoints());
            sr.setBeforeDan(DanUtil.getDanName(Math.max(1, u.getDanLevel() - 1)));
            sr.setAfterDan(u.getDanName());
            sr.setReason("官方赛程成绩录入与段位评定");
            sr.setOperatorName(i % 2 == 0 ? "admin" : "operator");
            sr.setCreateTime(LocalDateTime.now().minusMinutes(15 + i * 42L));
            scoreRecordMapper.insert(sr);
        }
    }

    private void initMarketing(List<SysUser> users) {
        String[][] banners = {
                {"2026华东城市掼蛋竞技公开赛火热报名中", "纯绿色智力竞技 · 冠军360积分与官方晋段认证", "/images/banner-1.svg", "TOURNAMENT", "1"},
                {"官方认证：高段位算牌与配合进阶训练营", "特级大师亲授 · 结业颁发官方电子认证证书", "/images/banner-2.svg", "COURSE", "1"},
                {"985畅打年卡 / 211季卡上线", "全国合作基地按基地维度独立赠送免费体验次数", "/images/banner-3.svg", "MEMBER", "0"}
        };
        for (int i = 0; i < banners.length; i++) {
            GdBanner b = new GdBanner();
            b.setTitle(banners[i][0]);
            b.setSubtitle(banners[i][1]);
            b.setImageUrl(banners[i][2]);
            b.setTargetType(banners[i][3]);
            b.setTargetId(Long.valueOf(banners[i][4]));
            b.setSortOrder(i + 1);
            b.setStatus(1);
            b.setCreateTime(LocalDateTime.now().minusDays(5 - i));
            bannerMapper.insert(b);
        }

        // 优惠券与邀请裂变
        for (int i = 0; i < 24; i++) {
            SysUser inviter = users.get(i % 12);
            SysUser invitee = users.get(20 + i);
            String c1 = String.format("FREE-INV-%04dA", i + 1);
            String c2 = String.format("FREE-INV-%04dB", i + 1);

            GdCoupon cp1 = new GdCoupon();
            cp1.setCouponCode(c1);
            cp1.setCouponName("好友邀请奖励免费体验券");
            cp1.setCouponType("INVITE_FREE");
            cp1.setUserId(inviter.getId());
            cp1.setUserNickname(inviter.getNickname());
            cp1.setApplicableBase("全国官方合作基地通用");
            cp1.setStatus(i % 4 == 0 ? 1 : 0);
            cp1.setExpireTime(LocalDateTime.now().plusDays(30));
            cp1.setSourceDesc("邀请好友「" + invitee.getNickname() + "」注册获赠");
            cp1.setCreateTime(LocalDateTime.now().minusHours(i * 3L + 2));
            couponMapper.insert(cp1);

            GdCoupon cp2 = new GdCoupon();
            cp2.setCouponCode(c2);
            cp2.setCouponName("新人受邀专属免费体验券");
            cp2.setCouponType("INVITE_FREE");
            cp2.setUserId(invitee.getId());
            cp2.setUserNickname(invitee.getNickname());
            cp2.setApplicableBase("全国官方合作基地通用");
            cp2.setStatus(0);
            cp2.setExpireTime(LocalDateTime.now().plusDays(30));
            cp2.setSourceDesc("通过好友「" + inviter.getNickname() + "」邀请注册获赠");
            cp2.setCreateTime(LocalDateTime.now().minusHours(i * 3L + 2));
            couponMapper.insert(cp2);

            GdInviteRecord ir = new GdInviteRecord();
            ir.setInviterId(inviter.getId());
            ir.setInviterName(inviter.getNickname());
            ir.setInviteeId(invitee.getId());
            ir.setInviteeName(invitee.getNickname());
            ir.setInviteCode(inviter.getInviteCode());
            ir.setRewardStatus(1);
            ir.setInviterCouponCode(c1);
            ir.setInviteeCouponCode(c2);
            ir.setCreateTime(LocalDateTime.now().minusHours(i * 3L + 2));
            inviteRecordMapper.insert(ir);
        }
    }

    private void initLogsAndJobsAndMonitor() {
        // 115条登录日志 + 110条操作日志 + 24条异常监控日志（完美支撑10+页分页与一键清空/导出）
        String[] browsers = {"Google Chrome", "Apple Safari", "Microsoft Edge"};
        String[] osList = {"Windows", "iOS", "macOS"};
        for (int i = 0; i < 115; i++) {
            SysLoginLog l = new SysLoginLog();
            l.setUsername(i % 5 == 0 ? "admin" : (i % 4 == 0 ? "operator" : String.format("player%02d", (i % 30) + 1)));
            l.setIpAddr("192.168.1." + (10 + (i % 180)));
            l.setLocation(i % 3 == 0 ? "江苏省南京市" : (i % 3 == 1 ? "重庆市渝北区" : "上海市静安区"));
            l.setBrowser(browsers[i % browsers.length]);
            l.setOs(osList[i % osList.length]);
            l.setStatus(i % 17 == 0 ? 0 : 1);
            l.setMessage(i % 17 == 0 ? "图形验证码输入错误，已拦截重试" : (i % 2 == 0 ? "登录成功（已开启30天持久会话）" : "登录成功"));
            l.setCreateTime(LocalDateTime.now().minusMinutes(5 + i * 18L));
            loginLogMapper.insert(l);
        }

        String[][] opDefs = {
                {"基地管理", "审核", "审核通过「天津海河竞技掼蛋馆」入驻申请并自动建档"},
                {"会员核销", "扫码扣次", "夫子庙基地馆长扫码核销选手次卡1次"},
                {"赛事管理", "成绩录入", "批量导入华东公开赛第一轮竞技积分与段位评定"},
                {"参数配置", "修改", "调整合规敏感词库，新增微信审核最新规范词条"},
                {"定时任务", "立即执行", "手动触发执行「定时清理磁盘任务」，释放临时导出空间"}
        };
        for (int i = 0; i < 110; i++) {
            String[] d = opDefs[i % opDefs.length];
            SysOperLog ol = new SysOperLog();
            ol.setModule(d[0]);
            ol.setBusinessType(d[1]);
            ol.setOperName(i % 3 == 0 ? "admin" : (i % 3 == 1 ? "operator" : "baseowner"));
            ol.setRequestMethod(i % 2 == 0 ? "POST" : "PUT");
            ol.setRequestUrl("/api/biz/" + (i % 2 == 0 ? "verify/scan" : "bases/audit"));
            ol.setIpAddr("192.168.1." + (20 + (i % 50)));
            ol.setRequestParams("{\"operator\":\"verified\",\"compliant\":true}");
            ol.setSummary(d[2]);
            ol.setCostMs(18L + (i % 95));
            ol.setStatus(1);
            ol.setCreateTime(LocalDateTime.now().minusMinutes(8 + i * 22L));
            operLogMapper.insert(ol);
        }

        String[][] errDefs = {
                {"合规校验拦截", "/api/biz/matches", "ComplianceViolationException", "拦截包含非绿色竞技表述的约局提交，保护小程序审核安全", "WARN"},
                {"对象存储探活", "/api/files/upload", "MinioConnectionWarning", "MinIO外部节点连接超时，已自动切换至本地容灾文件存储", "WARN"},
                {"微信订阅网关", "/api/biz/matches/notify", "SubscribeGatewayTimeoutException", "微信订阅消息回调短暂超时，队列已自动重试并成功触达", "ERROR"},
                {"核销防重锁", "/api/biz/verify/scan", "DuplicateVerifyLockException", "同一核销码3秒内重复扫码，已被并发幂等锁安全拦截", "WARN"}
        };
        for (int i = 0; i < 24; i++) {
            String[] e = errDefs[i % errDefs.length];
            SysErrorLog el = new SysErrorLog();
            el.setModule(e[0]);
            el.setRequestUrl(e[1]);
            el.setRequestMethod("POST");
            el.setExceptionType(e[2]);
            el.setErrorSummary(e[3]);
            el.setStackTrace("com.zhiyi.guandan." + e[2] + ": " + e[3] + "\n\tat com.zhiyi.guandan.service.GuardDispatcher.invoke(GuardDispatcher.java:84)\n\tat com.zhiyi.guandan.config.GlobalExceptionHandler.recordError(GlobalExceptionHandler.java:42)");
            el.setOperName(i % 2 == 0 ? "system-guard" : "player05");
            el.setIpAddr("127.0.0.1");
            el.setSeverity(e[4]);
            el.setResolved(i < 4 ? 0 : 1);
            el.setCreateTime(LocalDateTime.now().minusHours(1 + i * 4L));
            errorLogMapper.insert(el);
        }

        // 5个预置定时任务（含定时清理磁盘任务 + 服务运行健康巡检与自动恢复任务）
        String[][] jobDefs = {
                {"定时清理磁盘任务", "MONITOR", "diskCleanupTask", "0 0 3 * * ?", "每日凌晨3点自动清理过期导出文件、临时上传缓存与冗余日志，释放磁盘空间"},
                {"服务健康巡检与自动恢复守护", "MONITOR", "serviceHealthGuardTask", "0 */5 * * * ?", "每5分钟对MySQL、Redis、MinIO及核心子服务探活，异常时自动启动恢复"},
                {"约局超时自动归档任务", "SOCIAL", "matchExpireCleanupTask", "0 */30 * * * ?", "每30分钟自动将已开赛超过4小时的约局归档为已结束"},
                {"体验券到期自动失效任务", "MARKETING", "couponExpireTask", "0 15 0 * * ?", "每日凌晨检查并自动更新超期未核销体验券状态"},
                {"段位与积分排行榜缓存刷新", "BUSINESS", "rankCacheSyncTask", "0 */10 * * * ?", "每10分钟同步段位榜与积分榜热数据至Redis缓存"}
        };
        for (int i = 0; i < jobDefs.length; i++) {
            SysJob j = new SysJob();
            j.setJobName(jobDefs[i][0]);
            j.setJobGroup(jobDefs[i][1]);
            j.setInvokeTarget(jobDefs[i][2]);
            j.setCronExpression(jobDefs[i][3]);
            j.setStatus(1);
            j.setLastRunTime(LocalDateTime.now().minusMinutes(10 + i * 5L));
            j.setLastRunResult("上次调度执行成功，状态健康");
            j.setRemark(jobDefs[i][4]);
            j.setCreateTime(LocalDateTime.now().minusDays(15 - i));
            j.setUpdateTime(j.getCreateTime());
            jobMapper.insert(j);

            for (int k = 0; k < 6; k++) {
                SysJobLog jl = new SysJobLog();
                jl.setJobId(j.getId());
                jl.setJobName(j.getJobName());
                jl.setInvokeTarget(j.getInvokeTarget());
                jl.setStatus(1);
                jl.setDurationMs(15L + k * 9L);
                jl.setOutputMessage(i == 0
                        ? "磁盘定时清理完成：清理临时导出与过期缓存文件 4 个，当前可用磁盘充裕"
                        : (i == 1 ? "服务健康巡检完成：6 项核心服务全部健康运行" : "定时调度任务执行成功"));
                jl.setCreateTime(LocalDateTime.now().minusMinutes(10 + (i * 6 + k) * 25L));
                jobLogMapper.insert(jl);
            }
        }

        // 6个受监控核心服务（支持一键演练与自动启动恢复）
        String[][] svcs = {
                {"DB_MYSQL", "MySQL 8 数据库引擎", "jdbc:mysql://127.0.0.1:3306/guandan_platform", "UP", "1", "连接池活跃，SQL读写探活耗时 < 5ms"},
                {"CACHE_REDIS", "Redis 7 缓存与会话引擎", "redis://127.0.0.1:6379", "UP", "1", "验证码/30天Token会话缓存正常（支持本地TTL容灾）"},
                {"STORAGE_MINIO", "MinIO 对象存储服务", "http://127.0.0.1:9000/guandan-assets", "UP", "1", "基地封面与资质文件存储服务健康就绪"},
                {"WX_SUBSCRIBE", "微信满员订阅消息网关", "https://api.weixin.qq.com/cgi-bin/message/subscribe", "UP", "1", "约搭子满员自动通知队列运行正常，推送成功率 100%"},
                {"JOB_SCHEDULER", "动态定时任务调度引擎", "internal://ThreadPoolTaskScheduler", "UP", "1", "5个定时任务在线守护中，线程池负载正常"},
                {"DISK_GUARD", "本地磁盘空间与清理守卫", "fs://./data", "UP", "1", "已绑定定时磁盘清理任务，磁盘水位处于安全绿区"}
        };
        for (int i = 0; i < svcs.length; i++) {
            SysServiceMonitor sm = new SysServiceMonitor();
            sm.setServiceCode(svcs[i][0]);
            sm.setServiceName(svcs[i][1]);
            sm.setEndpoint(svcs[i][2]);
            sm.setStatus(svcs[i][3]);
            sm.setAutoRecover(Integer.parseInt(svcs[i][4]));
            sm.setRecoverCount(i == 1 || i == 3 ? 1 : 0);
            sm.setResponseMs(4L + i * 3L);
            sm.setLastCheckTime(LocalDateTime.now().minusMinutes(1));
            sm.setLastRecoverTime(i == 1 || i == 3 ? LocalDateTime.now().minusHours(6) : null);
            sm.setHealthDetail(svcs[i][5]);
            sm.setCreateTime(LocalDateTime.now().minusDays(10));
            monitorMapper.insert(sm);
        }
    }
}
