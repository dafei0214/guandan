package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.annotation.Log;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.*;
import com.guandan.system.mapper.*;
import com.guandan.system.service.SysRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/system/role")
@RequiredArgsConstructor
public class RoleController extends BaseCrudController<SysRoleService, SysRole> {
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserRoleMapper userRoleMapper;

    @Override public String permPrefix() { return "system:role"; }
    @Override public String moduleName() { return "角色管理"; }

    @Override
    protected void fill(List<SysRole> list) {
        if (list.size() != 1) return;
        SysRole r = list.get(0);
        r.setMenuIds(roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, r.getId()))
                .stream().map(SysRoleMenu::getMenuId).toList());
    }

    @Override
    protected void beforeSave(SysRole r, boolean isAdd) {
        if (r.getRoleKey() != null && service.count(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleKey, r.getRoleKey())
                .ne(r.getId() != null, SysRole::getId, r.getId())) > 0) throw new BizException("权限字符已存在");
        if (!isAdd && r.getId() == 1L) r.setRoleKey("admin");
        if (r.getStatus() == null && isAdd) r.setStatus(0);
    }

    @Override
    protected void afterSave(SysRole r, boolean isAdd) {
        if (r.getMenuIds() != null) saveMenus(r.getId(), r.getMenuIds());
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        if (ids.contains(1L)) throw new BizException("超级管理员角色不能删除");
        if (userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getRoleId, ids)) > 0)
            throw new BizException("角色已分配给用户，请先取消分配");
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, ids));
    }

    /** 分配菜单与按钮权限 */
    @PutMapping("/menus")
    @Perm("@:auth")
    @Log(title = "角色权限", type = Log.BizType.GRANT)
    @Transactional(rollbackFor = Exception.class)
    public R<Void> assign(@RequestBody SysRole body) {
        saveMenus(body.getId(), body.getMenuIds());
        return R.okMsg("权限已保存，用户刷新页面后生效");
    }

    private void saveMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds != null) for (Long mid : menuIds) roleMenuMapper.insert(new SysRoleMenu(roleId, mid));
    }
}
