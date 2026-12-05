package com.guandan.biz.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.guandan.biz.entity.GdMember;
import com.guandan.biz.entity.GdMemberRealAuth;
import com.guandan.biz.entity.GdRefundRule;
import com.guandan.biz.mapper.GdMemberMapper;
import com.guandan.biz.mapper.GdMemberRealAuthMapper;
import com.guandan.biz.mapper.GdRefundRuleMapper;
import com.guandan.common.exception.BizException;
import com.guandan.system.entity.SysConfig;
import com.guandan.system.mapper.SysConfigMapper;
import com.guandan.system.service.ConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.*;

/**
 * v3.1.1 渐进式实名认证、未成年人消费保护、可配置退款规则与小程序首审灰度开关服务。
 * <ul>
 *   <li>严守隐私安全：身份证号仅存 SHA-256 摘要与脱敏号（如 500106********1234），绝不落明文。</li>
 *   <li>严格执行 GB 11643-1999 18 位公民身份号码校验码与合法出生日期校验。</li>
 *   <li>首次实名原子防重发放 100 不可提现掼豆（参数 gd.auth.realname.rewardBeans）。</li>
 *   <li>已实名且未满 blockUnderAge（默认 16 周岁）会员禁止消费支付。</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class RealAuthComplianceService {
    private static final int[] ID_WEIGHTS = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
    private static final char[] ID_CODES = {'1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2'};
    private static final DateTimeFormatter BIRTH_FMT = DateTimeFormatter.ofPattern("uuuuMMdd").withResolverStyle(ResolverStyle.STRICT);

    private static final List<Map<String, String>> PRIVACY_ITEMS = List.of(
            Map.of("item", "手机号码", "purpose", "账号注册登录、短信验证码校验、约局/赛事开场通知及异常安全提醒", "scope", "必要（登录时）", "retention", "账号存续期间；注销后按法规脱敏处理"),
            Map.of("item", "实名姓名与身份证核验", "purpose", "渐进式实名防刷、未成年人（<16岁）消费保护、正式备案赛与 GB-GP 18级等级认定建档", "scope", "可选（渐进触发）", "retention", "仅存 SHA-256 摘要与脱敏号，绝不存明文"),
            Map.of("item", "地理位置信息", "purpose", "首页默认城市定位、推荐附近认证基地与即将开局牌桌、计算距离", "scope", "可选（拒绝可手动选城）", "retention", "仅单次查询使用，不持续后台追踪"),
            Map.of("item", "对局成绩与社区内容", "purpose", "个人积分/等级档案、排行榜展示、论坛帖子及好友/群组消息通信与安全审计", "scope", "使用对应功能时", "retention", "社区内容按监管要求留存不少于 6 个月"),
            Map.of("item", "订单与支付流水", "purpose", "赛事报名、场馆卡、商城购物、退款原路退回与财务对账开票", "scope", "发生交易时", "retention", "按电商与财税法规留存不少于 3 年")
    );

    private static final Set<String> ALLOWED_SWITCH_KEYS = Set.of(
            "mp.audit.mode",
            "mp.module.forum.enabled",
            "mp.module.im.enabled",
            "mp.module.shop.enabled",
            "mp.module.promo.enabled",
            "mp.module.coach.enabled",
            "gd.auth.realname.autoApprove",
            "gd.auth.realname.enforceConsume",
            "gd.auth.realname.rewardBeans",
            "gd.auth.minor.blockUnderAge",
            "gd.app.defaultCity",
            "gd.rank.standard",
            "gd.compliance.boundary"
    );

    private final GdMemberMapper memberMapper;
    private final GdMemberRealAuthMapper authMapper;
    private final GdRefundRuleMapper refundRuleMapper;
    private final SysConfigMapper configMapper;
    private final ConfigService configService;
    private final BeanService beanService;
    private final NotifyService notifyService;

    /** 公开合规配置、小程序首审灰度模块开关与生效退款规则 */
    public Map<String, Object> publicProfile() {
        boolean auditMode = configService.getBool("mp.audit.mode", false);
        Map<String, Boolean> modules = new LinkedHashMap<>();
        modules.put("forum", !auditMode && configService.getBool("mp.module.forum.enabled", true));
        modules.put("im", !auditMode && configService.getBool("mp.module.im.enabled", true));
        modules.put("shop", !auditMode && configService.getBool("mp.module.shop.enabled", true));
        modules.put("promo", !auditMode && configService.getBool("mp.module.promo.enabled", true));
        modules.put("coach", !auditMode && configService.getBool("mp.module.coach.enabled", true));

        List<GdRefundRule> rules = activeRefundRules();
        Map<String, GdRefundRule> ruleMap = new LinkedHashMap<>();
        for (GdRefundRule r : rules) ruleMap.put(r.getBizType(), r);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("defaultCity", configService.get("gd.app.defaultCity", "重庆市"));
        out.put("rankStandard", configService.get("gd.rank.standard", "GB-GP-18"));
        out.put("auditMode", auditMode);
        out.put("modules", modules);
        out.put("notice", configService.get("gd.compliance.notice", "绿色智力竞技 · 严禁赌博 · 掼豆仅作不可提现内部积分"));
        out.put("boundary", configService.get("gd.compliance.boundary",
                "本平台前台等级主标准采用 GB-GP 18级双轨体系（兼设沙坪坝区掼牌运动协会 SPX 001~006 团体标准映射），属行业协会体系内资质，非国家标准或职业资格。"));
        out.put("rewardBeans", (int) configService.getLong("gd.auth.realname.rewardBeans", 100));
        out.put("autoApprove", configService.getBool("gd.auth.realname.autoApprove", true));
        out.put("enforceConsume", configService.getBool("gd.auth.realname.enforceConsume", false));
        out.put("blockUnderAge", (int) configService.getLong("gd.auth.minor.blockUnderAge", 16));
        out.put("refundRules", rules);
        out.put("refundRuleMap", ruleMap);
        out.put("privacyItems", PRIVACY_ITEMS);
        return out;
    }

    public List<GdRefundRule> activeRefundRules() {
        return refundRuleMapper.selectList(new LambdaQueryWrapper<GdRefundRule>()
                .eq(GdRefundRule::getStatus, 0)
                .orderByAsc(GdRefundRule::getSort, GdRefundRule::getId));
    }

    /** 后台读取原始开关（不受 auditMode 短路影响） */
    public Map<String, Object> adminSwitches() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("mp.audit.mode", configService.getBool("mp.audit.mode", false));
        m.put("mp.module.forum.enabled", configService.getBool("mp.module.forum.enabled", true));
        m.put("mp.module.im.enabled", configService.getBool("mp.module.im.enabled", true));
        m.put("mp.module.shop.enabled", configService.getBool("mp.module.shop.enabled", true));
        m.put("mp.module.promo.enabled", configService.getBool("mp.module.promo.enabled", true));
        m.put("mp.module.coach.enabled", configService.getBool("mp.module.coach.enabled", true));
        m.put("gd.auth.realname.autoApprove", configService.getBool("gd.auth.realname.autoApprove", true));
        m.put("gd.auth.realname.enforceConsume", configService.getBool("gd.auth.realname.enforceConsume", false));
        m.put("gd.auth.realname.rewardBeans", (int) configService.getLong("gd.auth.realname.rewardBeans", 100));
        m.put("gd.auth.minor.blockUnderAge", (int) configService.getLong("gd.auth.minor.blockUnderAge", 16));
        m.put("gd.app.defaultCity", configService.get("gd.app.defaultCity", "重庆市"));
        m.put("gd.rank.standard", configService.get("gd.rank.standard", "GB-GP-18"));
        m.put("gd.compliance.boundary", configService.get("gd.compliance.boundary", ""));
        return m;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> saveAdminSwitches(Map<String, Object> body, String operator) {
        if (body == null || body.isEmpty()) return adminSwitches();
        for (Map.Entry<String, Object> e : body.entrySet()) {
            String k = e.getKey();
            if (!ALLOWED_SWITCH_KEYS.contains(k) || e.getValue() == null) continue;
            String val = String.valueOf(e.getValue()).trim();
            SysConfig exist = configMapper.selectOne(new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, k).last("limit 1"));
            if (exist != null) {
                exist.setConfigValue(val);
                exist.setUpdateBy(operator);
                configMapper.updateById(exist);
            } else {
                SysConfig c = new SysConfig();
                c.setConfigName(k);
                c.setConfigKey(k);
                c.setConfigValue(val);
                c.setConfigType(0);
                c.setConfigGroup(k.startsWith("mp.") ? "mp" : "compliance");
                c.setCreateBy(operator);
                configMapper.insert(c);
            }
            configService.evict(k);
        }
        return adminSwitches();
    }

    /** 查询当前会员实名状态与最近记录 */
    public Map<String, Object> myRealAuth(Long memberId) {
        GdMember m = memberMapper.selectById(memberId);
        if (m == null) throw new BizException("会员不存在");
        GdMemberRealAuth latest = authMapper.selectOne(new LambdaQueryWrapper<GdMemberRealAuth>()
                .eq(GdMemberRealAuth::getMemberId, memberId)
                .orderByDesc(GdMemberRealAuth::getId).last("limit 1"));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("realAuthStatus", m.getRealAuthStatus() == null ? 0 : m.getRealAuthStatus());
        out.put("realName", maskName(m.getRealName()));
        out.put("idCardMask", m.getIdCardMask());
        out.put("birthYear", m.getBirthYear());
        out.put("isMinor", m.getIsMinor() == null ? 0 : m.getIsMinor());
        out.put("realAuthTime", m.getRealAuthTime());
        out.put("rewarded", Integer.valueOf(1).equals(m.getRealAuthRewarded()));
        out.put("rewardBeans", (int) configService.getLong("gd.auth.realname.rewardBeans", 100));
        out.put("autoApprove", configService.getBool("gd.auth.realname.autoApprove", true));
        out.put("blockUnderAge", (int) configService.getLong("gd.auth.minor.blockUnderAge", 16));
        out.put("latest", latest);
        out.put("privacyItems", PRIVACY_ITEMS);
        return out;
    }

    /** 会员提交渐进式实名认证 */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberRealAuth submitRealAuth(Long memberId, String realNameRaw, String idCardRaw) {
        GdMember m = memberMapper.selectById(memberId);
        if (m == null) throw new BizException("会员不存在");
        if (Integer.valueOf(1).equals(m.getRealAuthStatus())) {
            throw new BizException("您已完成实名认证，无需重复提交");
        }
        long pending = authMapper.selectCount(new LambdaQueryWrapper<GdMemberRealAuth>()
                .eq(GdMemberRealAuth::getMemberId, memberId).eq(GdMemberRealAuth::getStatus, 0));
        if (pending > 0) {
            throw new BizException("您有一条实名申请正在审核中，请耐心等待");
        }

        String name = realNameRaw == null ? "" : realNameRaw.trim();
        if (!name.matches("^[\\u4e00-\\u9fa5·]{2,20}$")) {
            throw new BizException("请输入 2~20 位有效中文真实姓名");
        }
        String idCard = idCardRaw == null ? "" : idCardRaw.trim().toUpperCase(Locale.ROOT);
        LocalDate birth = parseAndValidateIdCard(idCard);

        int age = Period.between(birth, LocalDate.now()).getYears();
        int blockAge = (int) configService.getLong("gd.auth.minor.blockUnderAge", 16);
        int minorLevel = age < blockAge ? 2 : (age < 18 ? 1 : 0);

        String hash = sha256(idCard);
        long dup = authMapper.selectCount(new LambdaQueryWrapper<GdMemberRealAuth>()
                .eq(GdMemberRealAuth::getIdCardHash, hash)
                .in(GdMemberRealAuth::getStatus, 0, 1)
                .ne(GdMemberRealAuth::getMemberId, memberId));
        if (dup > 0) {
            throw new BizException("该身份证号已被其他账号绑定实名，如有疑问请联系客服");
        }

        boolean autoApprove = configService.getBool("gd.auth.realname.autoApprove", true);
        String mask = idCard.substring(0, 6) + "********" + idCard.substring(14);

        GdMemberRealAuth rec = new GdMemberRealAuth();
        rec.setMemberId(memberId);
        rec.setRealName(name);
        rec.setIdCardMask(mask);
        rec.setIdCardHash(hash);
        rec.setBirthDate(birth.toString());
        rec.setBirthYear(birth.getYear());
        rec.setAgeAtSubmit(age);
        rec.setMinorLevel(minorLevel);
        rec.setAuthChannel(autoApprove ? "IDCARD_MOCK" : "MANUAL");
        rec.setStatus(autoApprove ? 1 : 0);
        rec.setRewardBeans(0);
        if (autoApprove) {
            rec.setAuditBy("system-auto");
            rec.setAuditTime(LocalDateTime.now());
            rec.setAuditRemark(minorLevel == 2 ? "校验码自动通过（已标记<16岁限制消费）" : "校验码自动核验通过");
        }
        authMapper.insert(rec);

        if (autoApprove) {
            int awarded = applyVerifiedMember(m.getId(), rec);
            if (awarded > 0) {
                rec.setRewardBeans(awarded);
                authMapper.updateById(rec);
            }
        } else {
            memberMapper.update(null, new LambdaUpdateWrapper<GdMember>()
                    .eq(GdMember::getId, memberId)
                    .set(GdMember::getRealAuthStatus, 2));
        }
        return rec;
    }

    /** 后台人工审核实名申请（条件更新防并发重复发豆） */
    @Transactional(rollbackFor = Exception.class)
    public GdMemberRealAuth auditRealAuth(Long id, boolean approve, String remark, String operator) {
        GdMemberRealAuth rec = authMapper.selectById(id);
        if (rec == null) throw new BizException("实名记录不存在");
        int targetStatus = approve ? 1 : 2;
        int updated = authMapper.update(null, new LambdaUpdateWrapper<GdMemberRealAuth>()
                .eq(GdMemberRealAuth::getId, id)
                .eq(GdMemberRealAuth::getStatus, 0)
                .set(GdMemberRealAuth::getStatus, targetStatus)
                .set(GdMemberRealAuth::getAuditBy, operator)
                .set(GdMemberRealAuth::getAuditTime, LocalDateTime.now())
                .set(GdMemberRealAuth::getAuditRemark, remark == null || remark.isBlank() ? (approve ? "审核通过" : "信息不符") : remark.trim()));
        if (updated == 0) {
            throw new BizException("该实名申请已处理，请勿重复审核");
        }
        rec = authMapper.selectById(id);
        if (approve) {
            int awarded = applyVerifiedMember(rec.getMemberId(), rec);
            if (awarded > 0) {
                rec.setRewardBeans(awarded);
                authMapper.updateById(rec);
            }
        } else {
            memberMapper.update(null, new LambdaUpdateWrapper<GdMember>()
                    .eq(GdMember::getId, rec.getMemberId())
                    .eq(GdMember::getRealAuthStatus, 2)
                    .set(GdMember::getRealAuthStatus, 0));
            notifyService.send(rec.getMemberId(), NotifyService.TYPE_SYSTEM, "实名认证未通过",
                    "您的实名认证申请被驳回，原因：" + rec.getAuditRemark() + "。请核对后重新提交。", rec.getId(), false);
        }
        return rec;
    }

    /** 统一消费前置合规校验（未成年人 <16 岁强制拦截；可选消费前强制实名） */
    public void assertCanConsume(Long memberId, String scene) {
        if (memberId == null) return;
        GdMember m = memberMapper.selectById(memberId);
        if (m == null) return;
        String label = (scene == null || scene.isBlank()) ? "当前消费" : scene;
        int blockAge = (int) configService.getLong("gd.auth.minor.blockUnderAge", 16);
        if (Integer.valueOf(2).equals(m.getIsMinor())) {
            throw new BizException(403, "根据未成年人保护规定，未满 " + blockAge + " 周岁限制消费支付（" + label + "）");
        }
        if (configService.getBool("gd.auth.realname.enforceConsume", false)
                && !Integer.valueOf(1).equals(m.getRealAuthStatus())) {
            int reward = (int) configService.getLong("gd.auth.realname.rewardBeans", 100);
            throw new BizException(403, "请先完成实名认证后再进行" + label + (reward > 0 ? "（首次实名立赠 " + reward + " 掼豆）" : ""));
        }
    }

    private int applyVerifiedMember(Long memberId, GdMemberRealAuth rec) {
        memberMapper.update(null, new LambdaUpdateWrapper<GdMember>()
                .eq(GdMember::getId, memberId)
                .set(GdMember::getRealName, rec.getRealName())
                .set(GdMember::getRealAuthStatus, 1)
                .set(GdMember::getIdCardMask, rec.getIdCardMask())
                .set(GdMember::getBirthYear, rec.getBirthYear())
                .set(GdMember::getIsMinor, rec.getMinorLevel())
                .set(GdMember::getRealAuthTime, LocalDateTime.now()));

        int reward = (int) configService.getLong("gd.auth.realname.rewardBeans", 100);
        int awarded = 0;
        if (reward > 0) {
            // 原子条件更新，严格保证每位会员终身仅领一次首次实名掼豆
            int claimed = memberMapper.update(null, new LambdaUpdateWrapper<GdMember>()
                    .eq(GdMember::getId, memberId)
                    .eq(GdMember::getRealAuthRewarded, 0)
                    .set(GdMember::getRealAuthRewarded, 1));
            if (claimed > 0) {
                beanService.change(memberId, reward, BeanService.S_TASK, "REAL_AUTH", rec.getId(),
                        "首次完成实名认证奖励（不可提现）");
                awarded = reward;
            }
        }
        String extra = awarded > 0 ? ("，已发放 " + awarded + " 不可提现掼豆") : "";
        String minorTip = Integer.valueOf(2).equals(rec.getMinorLevel()) ? "（已开启未满16周岁消费保护）" : "";
        notifyService.send(memberId, NotifyService.TYPE_SYSTEM, "实名认证通过",
                "恭喜您完成山城约掼实名认证" + extra + minorTip + "。", rec.getId(), false);
        return awarded;
    }

    /** 严格校验 GB 11643-1999 18 位中国居民身份证号并解析出生日期 */
    public static LocalDate parseAndValidateIdCard(String idCard) {
        if (idCard == null || !idCard.matches("^[1-9]\\d{5}(19|20)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])\\d{3}[0-9X]$")) {
            throw new BizException("请输入正确的 18 位二代居民身份证号");
        }
        int sum = 0;
        for (int i = 0; i < 17; i++) {
            sum += (idCard.charAt(i) - '0') * ID_WEIGHTS[i];
        }
        char expected = ID_CODES[sum % 11];
        if (idCard.charAt(17) != expected) {
            throw new BizException("身份证号校验位不正确，请仔细核对");
        }
        LocalDate birth;
        try {
            birth = LocalDate.parse(idCard.substring(6, 14), BIRTH_FMT);
        } catch (Exception e) {
            throw new BizException("身份证号出生日期无效");
        }
        LocalDate today = LocalDate.now();
        if (birth.isAfter(today) || birth.isBefore(LocalDate.of(1910, 1, 1))) {
            throw new BizException("身份证号出生日期超出合理范围");
        }
        return birth;
    }

    /** 构造合法 18 位身份证校验位（供工具与测试复用） */
    public static char calcIdCardCheckChar(String first17) {
        int sum = 0;
        for (int i = 0; i < 17; i++) sum += (first17.charAt(i) - '0') * ID_WEIGHTS[i];
        return ID_CODES[sum % 11];
    }

    public static String maskName(String name) {
        if (name == null || name.isBlank()) return null;
        if (name.length() == 1) return "*";
        if (name.length() == 2) return name.charAt(0) + "*";
        return name.charAt(0) + "*".repeat(name.length() - 2) + name.charAt(name.length() - 1);
    }

    private static String sha256(String raw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
