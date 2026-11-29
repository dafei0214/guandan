package com.zhiyi.guandan.controller;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zhiyi.guandan.common.BusinessException;
import com.zhiyi.guandan.common.OperLog;
import com.zhiyi.guandan.common.R;
import com.zhiyi.guandan.common.UserContext;
import com.zhiyi.guandan.config.AuthInterceptor;
import com.zhiyi.guandan.entity.biz.GdCoupon;
import com.zhiyi.guandan.entity.biz.GdInviteRecord;
import com.zhiyi.guandan.entity.sys.*;
import com.zhiyi.guandan.mapper.*;
import com.zhiyi.guandan.service.CacheService;
import com.zhiyi.guandan.service.ComplianceService;
import com.zhiyi.guandan.util.CaptchaUtil;
import com.zhiyi.guandan.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final GdCouponMapper couponMapper;
    private final GdInviteRecordMapper inviteRecordMapper;
    private final CacheService cacheService;
    private final ComplianceService complianceService;
    private final JwtUtil jwtUtil;
    private final AuthInterceptor authInterceptor;

    @GetMapping("/captcha")
    public R<Map<String, Object>> captcha() {
        CaptchaUtil.CaptchaResult res = CaptchaUtil.generate4Digit();
        String uuid = UUID.randomUUID().toString().replace("-", "");
        int expireSec = complianceService.getIntConfig("auth.captcha.expire_seconds", 300);
        cacheService.set("captcha:" + uuid, res.code(), expireSec);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("uuid", uuid);
        data.put("image", res.imageBase64());
        data.put("expireSeconds", expireSec);
        return R.ok(data);
    }

    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody LoginReq req, HttpServletRequest request) {
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        if (username.isEmpty() || req.getPassword() == null || req.getPassword().isEmpty()) {
            throw new BusinessException("请输入账号和密码");
        }
        // 校验4位数字图形验证码
        if (req.getCaptchaUuid() == null || req.getCaptchaCode() == null || req.getCaptchaCode().trim().length() != 4) {
            recordLoginLog(username, request, 0, "请输入完整的4位数字图形验证码");
            throw new BusinessException("请输入完整的4位数字图形验证码");
        }
        String cachedCode = cacheService.get("captcha:" + req.getCaptchaUuid());
        cacheService.delete("captcha:" + req.getCaptchaUuid());
        if (cachedCode == null) {
            recordLoginLog(username, request, 0, "图形验证码已过期，请点击图片刷新");
            throw new BusinessException("图形验证码已过期，请点击图片刷新");
        }
        if (!cachedCode.equals(req.getCaptchaCode().trim())) {
            recordLoginLog(username, request, 0, "图形验证码错误");
            throw new BusinessException("图形验证码错误，请重新输入");
        }

        SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null || !BCrypt.checkpw(req.getPassword(), user.getPassword())) {
            recordLoginLog(username, request, 0, "账号或密码不正确");
            throw new BusinessException("账号或密码不正确");
        }
        if (Integer.valueOf(0).equals(user.getStatus())) {
            recordLoginLog(username, request, 0, "该账号已被管理员停用");
            throw new BusinessException("该账号已被停用，请联系管理员");
        }

        boolean remember = Boolean.TRUE.equals(req.getRememberLogin());
        JwtUtil.TokenPair tokenPair = jwtUtil.generateToken(user.getId(), user.getUsername(), remember);
        cacheService.set("auth:session:" + tokenPair.jti(), String.valueOf(user.getId()), tokenPair.expireSeconds());

        recordLoginLog(username, request, 1, remember ? "登录成功（已开启30天持久会话）" : "登录成功");

        UserContext.LoginUser lu = authInterceptor.buildLoginUser(user, tokenPair.jti());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", tokenPair.token());
        result.put("expireSeconds", tokenPair.expireSeconds());
        result.put("rememberLogin", remember);
        result.put("user", enrichUser(user));
        result.put("menus", buildUserMenuTree(lu));
        result.put("permissions", lu.getPermissions());
        result.put("roles", lu.getRoleCodes());
        return R.ok("登录成功", result);
    }

    @PostMapping("/register")
    public R<Map<String, Object>> register(@RequestBody RegisterReq req, HttpServletRequest request) {
        String username = req.getUsername() == null ? "" : req.getUsername().trim();
        String nickname = req.getNickname() == null || req.getNickname().isBlank() ? username : req.getNickname().trim();
        if (username.length() < 3) {
            throw new BusinessException("登录账号长度至少3位");
        }
        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new BusinessException("密码长度至少6位");
        }
        complianceService.validateGreenText(username, nickname);

        long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (exists > 0) {
            throw new BusinessException("该账号已被注册，请更换账号名");
        }

        SysUser inviter = null;
        if (req.getInviteCode() != null && !req.getInviteCode().isBlank()) {
            inviter = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getInviteCode, req.getInviteCode().trim().toUpperCase()));
        }

        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(BCrypt.hashpw(req.getPassword()));
        user.setNickname(nickname);
        user.setPhone(req.getPhone());
        user.setGender(1);
        user.setDanLevel(1);
        user.setDanName("业余一段");
        user.setTotalPoints(100);
        user.setMemberCardType("NONE");
        user.setInviteCode("GD" + String.valueOf(System.currentTimeMillis()).substring(7) + (new Random().nextInt(90) + 10));
        user.setInvitedBy(inviter != null ? inviter.getId() : null);
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);

        // 绑定普通竞技会员角色
        SysRole playerRole = roleMapper.selectOne(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, "PLAYER"));
        if (playerRole != null) {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(user.getId());
            ur.setRoleId(playerRole.getId());
            userRoleMapper.insert(ur);
        }

        boolean couponRewarded = false;
        if (inviter != null) {
            int days = complianceService.getIntConfig("marketing.invite.coupon_days", 30);
            String c1 = "FREE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            String c2 = "FREE-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            GdCoupon inviterCoupon = new GdCoupon();
            inviterCoupon.setCouponCode(c1);
            inviterCoupon.setCouponName("好友邀请奖励免费体验券");
            inviterCoupon.setCouponType("INVITE_FREE");
            inviterCoupon.setUserId(inviter.getId());
            inviterCoupon.setUserNickname(inviter.getNickname());
            inviterCoupon.setApplicableBase("全国官方合作基地通用");
            inviterCoupon.setStatus(0);
            inviterCoupon.setExpireTime(LocalDateTime.now().plusDays(days));
            inviterCoupon.setSourceDesc("成功邀请好友「" + user.getNickname() + "」注册获赠");
            inviterCoupon.setCreateTime(LocalDateTime.now());
            couponMapper.insert(inviterCoupon);

            GdCoupon inviteeCoupon = new GdCoupon();
            inviteeCoupon.setCouponCode(c2);
            inviteeCoupon.setCouponName("新人受邀专属免费体验券");
            inviteeCoupon.setCouponType("INVITE_FREE");
            inviteeCoupon.setUserId(user.getId());
            inviteeCoupon.setUserNickname(user.getNickname());
            inviteeCoupon.setApplicableBase("全国官方合作基地通用");
            inviteeCoupon.setStatus(0);
            inviteeCoupon.setExpireTime(LocalDateTime.now().plusDays(days));
            inviteeCoupon.setSourceDesc("通过好友「" + inviter.getNickname() + "」邀请注册获赠");
            inviteeCoupon.setCreateTime(LocalDateTime.now());
            couponMapper.insert(inviteeCoupon);

            GdInviteRecord rec = new GdInviteRecord();
            rec.setInviterId(inviter.getId());
            rec.setInviterName(inviter.getNickname());
            rec.setInviteeId(user.getId());
            rec.setInviteeName(user.getNickname());
            rec.setInviteCode(inviter.getInviteCode());
            rec.setRewardStatus(1);
            rec.setInviterCouponCode(c1);
            rec.setInviteeCouponCode(c2);
            rec.setCreateTime(LocalDateTime.now());
            inviteRecordMapper.insert(rec);
            couponRewarded = true;
        }

        recordLoginLog(username, request, 1, couponRewarded ? "新选手注册成功并触发邀请双边免费券奖励" : "新选手注册成功");
        JwtUtil.TokenPair tokenPair = jwtUtil.generateToken(user.getId(), user.getUsername(), true);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", tokenPair.token());
        data.put("user", enrichUser(user));
        data.put("couponRewarded", couponRewarded);
        return R.ok(couponRewarded ? "注册成功！您与邀请人已各获得1张基地免费体验券" : "注册成功", data);
    }

    @GetMapping("/me")
    public R<Map<String, Object>> me() {
        UserContext.LoginUser lu = UserContext.get();
        SysUser user = userMapper.selectById(lu.getUserId());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", enrichUser(user));
        result.put("menus", buildUserMenuTree(lu));
        result.put("permissions", lu.getPermissions());
        result.put("roles", lu.getRoleCodes());
        return R.ok(result);
    }

    @PostMapping("/change-password")
    @OperLog(module = "账号安全", type = "修改密码", summary = "用户修改个人登录密码")
    public R<Void> changePassword(@RequestBody ChangePwdReq req) {
        if (req.getOldPassword() == null || req.getNewPassword() == null) {
            throw new BusinessException("请填写原密码与新密码");
        }
        if (req.getNewPassword().length() < 6) {
            throw new BusinessException("新密码长度不得少于6位");
        }
        if (req.getConfirmPassword() != null && !req.getNewPassword().equals(req.getConfirmPassword())) {
            throw new BusinessException("两次输入的新密码不一致");
        }
        SysUser user = userMapper.selectById(UserContext.getUserId());
        if (!BCrypt.checkpw(req.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        user.setPassword(BCrypt.hashpw(req.getNewPassword()));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        return R.ok("密码修改成功，请妥善保管新密码", null);
    }

    @PostMapping("/logout")
    public R<Void> logout(HttpServletRequest request) {
        UserContext.LoginUser lu = UserContext.get();
        if (lu != null) {
            cacheService.set("auth:revoked:" + lu.getTokenId(), "REVOKED", 30L * 24 * 3600);
            recordLoginLog(lu.getUsername(), request, 1, "安全退出登录");
        }
        return R.ok("已安全退出登录", null);
    }

    private SysUser enrichUser(SysUser user) {
        List<SysUserRole> urs = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getId()));
        List<Long> rids = urs.stream().map(SysUserRole::getRoleId).toList();
        user.setRoleIds(rids);
        if (!rids.isEmpty()) {
            user.setRoleNames(roleMapper.selectBatchIds(rids).stream().map(SysRole::getRoleName).toList());
        } else {
            user.setRoleNames(List.of());
        }
        return user;
    }

    private List<SysMenu> buildUserMenuTree(UserContext.LoginUser lu) {
        List<SysMenu> allMenus = menuMapper.selectList(
                new LambdaQueryWrapper<SysMenu>()
                        .in(SysMenu::getMenuType, List.of("D", "M"))
                        .eq(SysMenu::getStatus, 1)
                        .eq(SysMenu::getVisible, 1)
                        .orderByAsc(SysMenu::getSortOrder));

        Set<Long> allowedIds;
        if (lu.isSuperAdmin()) {
            allowedIds = allMenus.stream().map(SysMenu::getId).collect(Collectors.toSet());
        } else {
            List<SysUserRole> urs = userRoleMapper.selectList(
                    new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, lu.getUserId()));
            Set<Long> rids = urs.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
            if (rids.isEmpty()) return List.of();
            allowedIds = roleMenuMapper.selectList(
                            new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, rids))
                    .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toSet());
        }

        List<SysMenu> dirs = allMenus.stream()
                .filter(m -> "D".equals(m.getMenuType()) && Long.valueOf(0L).equals(m.getParentId()))
                .toList();
        List<SysMenu> result = new ArrayList<>();
        for (SysMenu dir : dirs) {
            List<SysMenu> children = allMenus.stream()
                    .filter(m -> "M".equals(m.getMenuType()) && dir.getId().equals(m.getParentId())
                            && (lu.isSuperAdmin() || allowedIds.contains(m.getId())))
                    .toList();
            if (!children.isEmpty()) {
                dir.setChildren(children);
                result.add(dir);
            }
        }
        return result;
    }

    private void recordLoginLog(String username, HttpServletRequest request, int status, String msg) {
        try {
            SysLoginLog log = new SysLoginLog();
            log.setUsername(username);
            log.setIpAddr(request.getRemoteAddr());
            log.setLocation("本地/企业内网");
            String ua = request.getHeader("User-Agent");
            log.setBrowser(parseBrowser(ua));
            log.setOs(parseOs(ua));
            log.setStatus(status);
            log.setMessage(msg);
            log.setCreateTime(LocalDateTime.now());
            loginLogMapper.insert(log);
        } catch (Exception ignored) {
        }
    }

    private String parseBrowser(String ua) {
        if (ua == null) return "Unknown";
        if (ua.contains("Edg")) return "Microsoft Edge";
        if (ua.contains("Chrome")) return "Google Chrome";
        if (ua.contains("Safari")) return "Apple Safari";
        if (ua.contains("Firefox")) return "Mozilla Firefox";
        return "Web Client";
    }

    private String parseOs(String ua) {
        if (ua == null) return "Unknown";
        if (ua.contains("Windows")) return "Windows";
        if (ua.contains("iPhone") || ua.contains("iPad")) return "iOS";
        if (ua.contains("Mac OS")) return "macOS";
        if (ua.contains("Android")) return "Android";
        if (ua.contains("Linux")) return "Linux";
        return "Other OS";
    }

    @Data
    public static class LoginReq {
        private String username;
        private String password;
        private String captchaUuid;
        private String captchaCode;
        private Boolean rememberLogin;
    }

    @Data
    public static class RegisterReq {
        private String username;
        private String password;
        private String nickname;
        private String phone;
        private String inviteCode;
    }

    @Data
    public static class ChangePwdReq {
        private String oldPassword;
        private String newPassword;
        private String confirmPassword;
    }
}
