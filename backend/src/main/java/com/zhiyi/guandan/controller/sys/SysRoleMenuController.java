package com.zhiyi.guandan.controller.sys;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.zhiyi.guandan.common.*;
import com.zhiyi.guandan.entity.sys.SysMenu;
import com.zhiyi.guandan.entity.sys.SysRole;
import com.zhiyi.guandan.entity.sys.SysRoleMenu;
import com.zhiyi.guandan.mapper.SysMenuMapper;
import com.zhiyi.guandan.mapper.SysRoleMapper;
import com.zhiyi.guandan.mapper.SysRoleMenuMapper;
import com.zhiyi.guandan.util.SortHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/api/sys")
@RequiredArgsConstructor
public class SysRoleMenuController {
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    private static final Map<String, String> SORT_COLS = Map.of(
            "id", "id", "roleCode", "role_code", "roleName", "role_name",
            "sortOrder", "sort_order", "status", "status", "createTime", "create_time"
    );

    @GetMapping("/roles")
    @RequirePerm("sys:role:list")
    public R<PageResult<SysRole>> listRoles(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        QueryWrapper<SysRole> qw = new QueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like("role_name", keyword).or().like("role_code", keyword));
        }
        if (status != null) qw.eq("status", status);
        SortHelper.applySort(qw, sortField, sortOrder, SORT_COLS);
        Page<SysRole> page = roleMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        for (SysRole r : page.getRecords()) {
            List<Long> mids = roleMenuMapper.selectList(
                    new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, r.getId()))
                    .stream().map(SysRoleMenu::getMenuId).toList();
            r.setMenuIds(mids);
        }
        return R.ok(PageResult.of(page));
    }

    @GetMapping("/roles/all")
    public R<List<SysRole>> allRoles() {
        return R.ok(roleMapper.selectList(new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getSortOrder)));
    }

    @GetMapping("/roles/{id}")
    @RequirePerm("sys:role:list")
    public R<SysRole> roleDetail(@PathVariable Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) throw new BusinessException("角色不存在");
        role.setMenuIds(roleMenuMapper.selectList(
                new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id))
                .stream().map(SysRoleMenu::getMenuId).toList());
        return R.ok(role);
    }

    @PostMapping("/roles")
    @RequirePerm("sys:role:add")
    @OperLog(module = "角色权限", type = "新增", summary = "新增角色")
    public R<SysRole> createRole(@RequestBody SysRole role) {
        if (role.getRoleCode() == null || role.getRoleName() == null) {
            throw new BusinessException("角色编码与名称不能为空");
        }
        if (roleMapper.selectCount(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, role.getRoleCode())) > 0) {
            throw new BusinessException("角色编码已存在");
        }
        if (role.getStatus() == null) role.setStatus(1);
        if (role.getSortOrder() == null) role.setSortOrder(10);
        role.setCreateTime(LocalDateTime.now());
        role.setUpdateTime(LocalDateTime.now());
        roleMapper.insert(role);
        return R.ok("新增角色成功", role);
    }

    @PutMapping("/roles/{id}")
    @RequirePerm("sys:role:edit")
    @OperLog(module = "角色权限", type = "修改", summary = "修改角色基础信息")
    public R<SysRole> updateRole(@PathVariable Long id, @RequestBody SysRole req) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) throw new BusinessException("角色不存在");
        role.setRoleName(req.getRoleName());
        role.setDescription(req.getDescription());
        role.setSortOrder(req.getSortOrder());
        role.setStatus(req.getStatus());
        role.setUpdateTime(LocalDateTime.now());
        roleMapper.updateById(role);
        return R.ok("更新成功", role);
    }

    @DeleteMapping("/roles/{id}")
    @RequirePerm("sys:role:delete")
    @OperLog(module = "角色权限", type = "删除", summary = "删除角色")
    public R<Void> deleteRole(@PathVariable Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role != null && "SUPER_ADMIN".equals(role.getRoleCode())) {
            throw new BusinessException("超级管理员角色不可删除");
        }
        roleMapper.deleteById(id);
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        return R.ok("删除成功", null);
    }

    @GetMapping("/menus/tree")
    @RequirePerm("sys:role:list")
    public R<List<SysMenu>> menuTree() {
        List<SysMenu> all = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSortOrder, SysMenu::getId));
        Map<Long, SysMenu> map = new LinkedHashMap<>();
        all.forEach(m -> { m.setChildren(new ArrayList<>()); map.put(m.getId(), m); });
        List<SysMenu> roots = new ArrayList<>();
        for (SysMenu m : all) {
            if (Long.valueOf(0L).equals(m.getParentId())) {
                roots.add(m);
            } else if (map.containsKey(m.getParentId())) {
                map.get(m.getParentId()).getChildren().add(m);
            }
        }
        return R.ok(roots);
    }

    @PutMapping("/roles/{id}/permissions")
    @RequirePerm("sys:role:perm")
    @OperLog(module = "角色权限", type = "权限配置", summary = "配置角色页面菜单及按钮权限")
    public R<Void> saveRolePermissions(@PathVariable Long id, @RequestBody Map<String, List<Long>> body) {
        List<Long> menuIds = body.getOrDefault("menuIds", List.of());
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        for (Long mid : menuIds) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(id);
            rm.setMenuId(mid);
            roleMenuMapper.insert(rm);
        }
        return R.ok("页面及按钮权限配置已实时生效", null);
    }
}
