package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.LoginUser;
import com.guandan.framework.auth.SecurityUtils;
import com.guandan.framework.auth.TokenService;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.*;
import com.guandan.system.mapper.SysUserRoleMapper;
import com.guandan.system.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/system/user")
@RequiredArgsConstructor
public class UserController extends BaseCrudController<SysUserService, SysUser> {
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleService roleService;
    private final ConfigService configService;
    private final TokenService tokenService;

    private boolean isSuperAdmin() {
        LoginUser cur = SecurityUtils.get();
        return cur != null && (cur.isAdmin() || cur.getPerms().contains("*:*:*"));
    }

    @Override public String permPrefix() { return "system:user"; }
    @Override public String moduleName() { return "用户管理"; }
    @Override protected Set<String> templateExclude() { return Set.of("loginIp", "loginTime"); }

    @Override
    protected void fill(List<SysUser> list) {
        if (list.isEmpty()) return;
        List<SysUserRole> urs = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>()
                .in(SysUserRole::getUserId, list.stream().map(SysUser::getId).toList()));
        Map<Long, String> roleNames = roleService.list().stream().collect(Collectors.toMap(SysRole::getId, SysRole::getRoleName));
        Set<Long> bids = list.stream().map(SysUser::getBaseId).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> baseNames = new HashMap<>();
        if (!bids.isEmpty()) jdbcTemplate.queryForList("select id, name from gd_base where id in (" + bids.stream().map(String::valueOf).collect(Collectors.joining(",")) + ")")
                .forEach(m -> baseNames.put(((Number) m.get("id")).longValue(), (String) m.get("name")));
        for (SysUser u : list) {
            u.setBaseName(u.getBaseId() == null ? null : baseNames.get(u.getBaseId()));
            List<Long> ids = urs.stream().filter(x -> x.getUserId().equals(u.getId())).map(SysUserRole::getRoleId).toList();
            u.setRoleIds(ids);
            u.setRoleNames(ids.stream().map(roleNames::get).filter(Objects::nonNull).collect(Collectors.joining("、")));
        }
    }

    @Override
    protected void beforeSave(SysUser u, boolean isAdd) {
        if (u.getRoleIds() != null && u.getRoleIds().contains(1L) && !isSuperAdmin()) {
            throw new BizException(403, "仅超级管理员可授予超级管理员角色");
        }
        if (isAdd) {
            if (u.getUsername() == null || u.getUsername().isBlank()) throw new BizException("登录账号不能为空");
            if (service.count(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, u.getUsername())) > 0)
                throw new BizException("登录账号 " + u.getUsername() + " 已存在");
            String pwd = u.getPassword() == null || u.getPassword().isBlank() ? configService.get("sys.user.initPassword", "Gd123456") : u.getPassword();
            AuthController.checkPassword(pwd);
            u.setPassword(AuthController.ENCODER.encode(pwd));
            if (u.getStatus() == null) u.setStatus(0);
            if (u.getNickname() == null) u.setNickname(u.getUsername());
        } else {
            if (Long.valueOf(1L).equals(u.getId()) && !isSuperAdmin()) {
                throw new BizException(403, "无权修改超级管理员账号");
            }
            u.setUsername(null);
            u.setPassword(null);
            if (Long.valueOf(1L).equals(u.getId()) && u.getStatus() != null && u.getStatus() == 1) throw new BizException("超级管理员不能停用");
        }
    }

    @Override
    protected void afterSave(SysUser u, boolean isAdd) {
        if (u.getRoleIds() != null) {
            if (Long.valueOf(1L).equals(u.getId()) && !u.getRoleIds().contains(1L)) {
                throw new BizException("超级管理员必须保留超级管理员角色");
            }
            userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, u.getId()));
            for (Long rid : u.getRoleIds().stream().distinct().toList()) userRoleMapper.insert(new SysUserRole(u.getId(), rid));
        }
        if (!isAdd && (u.getRoleIds() != null || Integer.valueOf(1).equals(u.getStatus()))) {
            tokenService.removeByUser(LoginUser.TYPE_ADMIN, u.getId());
        }
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        if (ids.contains(1L)) throw new BizException("超级管理员不能删除");
        if (ids.contains(SecurityUtils.userId())) throw new BizException("不能删除当前登录用户");
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, ids));
        ids.forEach(id -> tokenService.removeByUser(LoginUser.TYPE_ADMIN, id));
    }

    @PutMapping("/resetPwd")
    @Perm("@:resetPwd")
    @Log(title = "用户管理", type = Log.BizType.UPDATE, saveParam = false)
    public R<Void> resetPwd(@RequestBody SysUser body) {
        if (body == null || body.getId() == null) throw new BizException("缺少用户ID");
        if (Long.valueOf(1L).equals(body.getId()) && !isSuperAdmin()) {
            throw new BizException(403, "仅超级管理员可重置超级管理员密码");
        }
        if (service.getById(body.getId()) == null) throw new BizException("用户不存在");
        String pwd = body.getPassword() == null || body.getPassword().isBlank() ? configService.get("sys.user.initPassword", "Gd123456") : body.getPassword();
        AuthController.checkPassword(pwd);
        SysUser u = new SysUser();
        u.setId(body.getId());
        u.setPassword(AuthController.ENCODER.encode(pwd));
        service.updateById(u);
        tokenService.removeByUser(LoginUser.TYPE_ADMIN, body.getId());
        return R.okMsg("密码已重置，已强制目标账号重新登录");
    }

    @PutMapping("/status")
    @Perm("@:edit")
    @Log(title = "用户管理", type = Log.BizType.UPDATE)
    public R<Void> status(@RequestBody SysUser body) {
        if (body == null || body.getId() == null) throw new BizException("缺少用户ID");
        if (Long.valueOf(1L).equals(body.getId())) throw new BizException("超级管理员不能停用");
        if (service.getById(body.getId()) == null) throw new BizException("用户不存在");
        SysUser u = new SysUser();
        u.setId(body.getId());
        u.setStatus(body.getStatus());
        service.updateById(u);
        if (Integer.valueOf(1).equals(body.getStatus())) {
            tokenService.removeByUser(LoginUser.TYPE_ADMIN, body.getId());
        }
        return R.ok();
    }
}
