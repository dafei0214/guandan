package com.guandan.framework.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.guandan.common.annotation.Anonymous;
import com.guandan.common.annotation.Perm;
import com.guandan.common.core.R;
import com.guandan.framework.crud.BaseCrudController;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 认证与鉴权拦截器
 * /api/admin/** 需后台用户令牌并校验权限标识；/api/app/** 需会员令牌；@Anonymous 标注的接口放行
 */
@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
    private final TokenService tokenService;
    private final ObjectMapper objectMapper;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler) throws Exception {
        if (!(handler instanceof HandlerMethod hm)) return true;
        LoginUser user = tokenService.get(req);
        SecurityUtils.set(user);
        boolean anonymous = hm.hasMethodAnnotation(Anonymous.class) || hm.getBeanType().isAnnotationPresent(Anonymous.class);
        if (anonymous) return true;
        String uri = req.getRequestURI();
        if (user == null) return write(resp, 401, "登录状态已过期，请重新登录");
        if ((uri.startsWith("/api/admin/") || uri.startsWith("/api/auth/")) && !LoginUser.TYPE_ADMIN.equals(user.getUserType()))
            return write(resp, 401, "请使用管理员账号登录");
        if (uri.startsWith("/api/app/") && !LoginUser.TYPE_APP.equals(user.getUserType())) return write(resp, 401, "请使用会员账号登录");

        Perm perm = hm.getMethodAnnotation(Perm.class);
        if (perm == null) perm = hm.getBeanType().getAnnotation(Perm.class);
        if (perm != null && !user.isAdmin() && !user.getPerms().contains("*:*:*")) {
            String prefix = hm.getBean() instanceof BaseCrudController<?, ?> c ? c.permPrefix() : "";
            boolean ok = false;
            for (String p : perm.value()) {
                String need = p.startsWith("@") ? prefix + p.substring(1) : p;
                if (user.getPerms().contains(need)) { ok = true; break; }
            }
            if (!ok) return write(resp, 403, "没有访问权限，请联系管理员授权");
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest req, HttpServletResponse resp, Object handler, Exception ex) {
        SecurityUtils.clear();
    }

    private boolean write(HttpServletResponse resp, int code, String msg) throws Exception {
        resp.setStatus(200);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(objectMapper.writeValueAsString(R.fail(code, msg)));
        return false;
    }
}
