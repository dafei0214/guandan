package com.guandan.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.system.entity.*;
import com.guandan.system.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/** 角色、权限标识、菜单树计算 */
@Service
@RequiredArgsConstructor
public class PermissionService {
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;

    public List<SysRole> roles(Long userId) {
        List<Long> ids = userRoleMapper.selectList(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId))
                .stream().map(SysUserRole::getRoleId).toList();
        if (ids.isEmpty()) return new ArrayList<>();
        return roleMapper.selectList(new LambdaQueryWrapper<SysRole>().in(SysRole::getId, ids).eq(SysRole::getStatus, 0));
    }

    public Set<String> roleKeys(Long userId) {
        return roles(userId).stream().map(SysRole::getRoleKey).collect(Collectors.toSet());
    }

    /** 用户可访问菜单（含按钮） */
    public List<SysMenu> menus(Long userId) {
        List<SysRole> roles = roles(userId);
        LambdaQueryWrapper<SysMenu> qw = new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getStatus, 0)
                .orderByAsc(SysMenu::getParentId).orderByAsc(SysMenu::getSort);
        if (roles.stream().noneMatch(r -> "admin".equals(r.getRoleKey()))) {
            if (roles.isEmpty()) return new ArrayList<>();
            Set<Long> menuIds = roleMenuMapper.selectList(new LambdaQueryWrapper<SysRoleMenu>()
                    .in(SysRoleMenu::getRoleId, roles.stream().map(SysRole::getId).toList()))
                    .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toSet());
            if (menuIds.isEmpty()) return new ArrayList<>();
            qw.in(SysMenu::getId, menuIds);
        }
        return menuMapper.selectList(qw);
    }

    public Set<String> perms(Long userId) {
        Set<String> roleKeys = roleKeys(userId);
        if (roleKeys.contains("admin")) return new HashSet<>(Set.of("*:*:*"));
        return menus(userId).stream().map(SysMenu::getPerms).filter(p -> p != null && !p.isBlank())
                .flatMap(p -> Arrays.stream(p.split(","))).map(String::trim).collect(Collectors.toSet());
    }

    /** 路由菜单树（目录 + 菜单，不含按钮），二级结构 */
    public List<SysMenu> routerTree(Long userId) {
        List<SysMenu> list = menus(userId).stream().filter(m -> !"F".equals(m.getMenuType())).toList();
        return buildTree(list, 0L);
    }

    public static List<SysMenu> buildTree(List<SysMenu> all, Long parentId) {
        List<SysMenu> res = new ArrayList<>();
        for (SysMenu m : all) {
            if (Objects.equals(m.getParentId(), parentId)) {
                m.setChildren(buildTree(all, m.getId()));
                res.add(m);
            }
        }
        res.sort(Comparator.comparing(m -> m.getSort() == null ? 0 : m.getSort()));
        return res;
    }
}
