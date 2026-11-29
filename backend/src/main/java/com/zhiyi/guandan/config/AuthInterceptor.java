package com.zhiyi.guandan.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhiyi.guandan.common.R;
import com.zhiyi.guandan.common.UserContext;
import com.zhiyi.guandan.entity.sys.*;
import com.zhiyi.guandan.mapper.*;
import com.zhiyi.guandan.service.CacheService;
import com.zhiyi.guandan.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.*;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    private final JwtUtil jwtUtil;
    private final CacheService cacheService;
    private final SysUserMapper userMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysMenuMapper menuMapper;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        } else if (token == null || token.isBlank()) {
            token = request.getParameter("token");
        }
        if (token == null || token.isBlank()) {
            writeUnauthorized(response, "登录已过期或未登录，请先登录");
            return false;
        }
        try {
            Claims claims = jwtUtil.parseToken(token);
            String jti = claims.getId();
            if ("REVOKED".equals(cacheService.get("auth:revoked:" + jti))) {
                writeUnauthorized(response, "登录会话已退出，请重新登录");
                return false;
            }
            Long userId = Long.valueOf(claims.getSubject());
            SysUser user = userMapper.selectById(userId);
            if (user == null || Integer.valueOf(0).equals(user.getStatus())) {
                writeUnauthorized(response, "账号不存在或已被停用");
                return false;
            }
            UserContext.LoginUser lu = buildLoginUser(user, jti);
            UserContext.set(lu);
            return true;
        } catch (Exception e) {
            writeUnauthorized(response, "登录凭证无效或已超时，请重新登录");
            return false;
        }
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }

    public UserContext.LoginUser buildLoginUser(SysUser user, String jti) {
        UserContext.LoginUser lu = new UserContext.LoginUser();
        lu.setUserId(user.getId());
        lu.setUsername(user.getUsername());
        lu.setNickname(user.getNickname());
        lu.setTokenId(jti);

        List<SysUserRole> urs = userRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, user.getId()));
        Set<Long> roleIds = urs.stream().map(SysUserRole::getRoleId).collect(Collectors.toSet());
        if (roleIds.isEmpty()) {
            return lu;
        }
        List<SysRole> roles = roleMapper.selectBatchIds(roleIds);
        Set<String> roleCodes = roles.stream().map(SysRole::getRoleCode).collect(Collectors.toSet());
        lu.setRoleCodes(roleCodes);
        boolean isSuper = roleCodes.contains("SUPER_ADMIN");
        lu.setSuperAdmin(isSuper);

        if (isSuper) {
            List<SysMenu> allMenus = menuMapper.selectList(null);
            Set<String> perms = allMenus.stream()
                    .map(SysMenu::getPermCode)
                    .filter(p -> p != null && !p.isBlank())
                    .collect(Collectors.toSet());
            perms.add("*:*:*");
            lu.setPermissions(perms);
        } else {
            List<SysRoleMenu> rms = roleMenuMapper.selectList(
                    new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds));
            Set<Long> menuIds = rms.stream().map(SysRoleMenu::getMenuId).collect(Collectors.toSet());
            if (!menuIds.isEmpty()) {
                List<SysMenu> menus = menuMapper.selectBatchIds(menuIds);
                Set<String> perms = menus.stream()
                        .map(SysMenu::getPermCode)
                        .filter(p -> p != null && !p.isBlank())
                        .collect(Collectors.toSet());
                lu.setPermissions(perms);
            }
        }
        return lu;
    }

    private void writeUnauthorized(HttpServletResponse response, String msg) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(R.fail(401, msg)));
    }
}
