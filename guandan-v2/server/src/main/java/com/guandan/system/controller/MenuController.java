package com.guandan.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.common.exception.BizException;
import com.guandan.framework.crud.BaseCrudController;
import com.guandan.system.entity.SysMenu;
import com.guandan.system.entity.SysRoleMenu;
import com.guandan.system.mapper.SysRoleMenuMapper;
import com.guandan.system.service.PermissionService;
import com.guandan.system.service.SysMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** 菜单与按钮权限配置 */
@RestController
@RequestMapping("/api/admin/system/menu")
@RequiredArgsConstructor
public class MenuController extends BaseCrudController<SysMenuService, SysMenu> {
    private final SysRoleMenuMapper roleMenuMapper;

    @Override public String permPrefix() { return "system:menu"; }
    @Override public String moduleName() { return "菜单权限"; }

    @GetMapping("/tree")
    @Perm({"@:list", "system:role:list"})
    public R<List<SysMenu>> tree(@RequestParam(required = false) String menuName) {
        List<SysMenu> all = service.list(new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSort));
        if (menuName != null && !menuName.isBlank()) {
            return R.ok(all.stream().filter(m -> m.getMenuName().contains(menuName)).toList());
        }
        return R.ok(PermissionService.buildTree(all, 0L));
    }

    @Override
    protected void beforeSave(SysMenu m, boolean isAdd) {
        if (m.getParentId() == null) m.setParentId(0L);
        if (m.getId() != null && m.getId().equals(m.getParentId())) throw new BizException("上级菜单不能是自己");
        if (isAdd && m.getStatus() == null) m.setStatus(0);
        if (isAdd && m.getVisible() == null) m.setVisible(0);
    }

    @Override
    protected void beforeDelete(List<Long> ids) {
        if (service.count(new LambdaQueryWrapper<SysMenu>().in(SysMenu::getParentId, ids)) > 0) throw new BizException("存在子菜单，不允许删除");
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getMenuId, ids));
    }
}
