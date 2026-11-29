package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.auth.SecurityUtils;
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
            u.setUsername(null);
            u.setPassword(null);
            if (u.getId() == 1L && u.getStatus() != null && u.getStatus() == 1) throw new BizException("超级管理员不能停用");
        }
    }

    @Override
    protected void afterSave(SysUser u, boolean isAdd) {
        if (u.getRoleIds() == null) return;
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, u.getId()));
        for (Long rid : u.getRoleIds()) userRoleMapper.insert(new SysUserRole(u.getId(), rid));
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        if (ids.contains(1L)) throw new BizException("超级管理员不能删除");
        if (ids.contains(SecurityUtils.userId())) throw new BizException("不能删除当前登录用户");
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, ids));
    }

    @PutMapping("/resetPwd")
    @Perm("@:resetPwd")
    @Log(title = "用户管理", type = Log.BizType.UPDATE, saveParam = false)
    public R<Void> resetPwd(@RequestBody SysUser body) {
        String pwd = body.getPassword() == null || body.getPassword().isBlank() ? configService.get("sys.user.initPassword", "Gd123456") : body.getPassword();
        AuthController.checkPassword(pwd);
        SysUser u = new SysUser();
        u.setId(body.getId());
        u.setPassword(AuthController.ENCODER.encode(pwd));
        service.updateById(u);
        return R.okMsg("密码已重置为：" + pwd);
    }

    @PutMapping("/status")
    @Perm("@:edit")
    @Log(title = "用户管理", type = Log.BizType.UPDATE)
    public R<Void> status(@RequestBody SysUser body) {
        if (body.getId() == 1L) throw new BizException("超级管理员不能停用");
        SysUser u = new SysUser();
        u.setId(body.getId());
        u.setStatus(body.getStatus());
        service.updateById(u);
        return R.ok();
    }
}
