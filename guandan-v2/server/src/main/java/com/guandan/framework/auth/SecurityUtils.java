package com.guandan.framework.auth;

import com.guandan.common.exception.BizException;

/** 当前登录用户上下文 */
public final class SecurityUtils {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();
    private SecurityUtils() {}

    public static void set(LoginUser u) { HOLDER.set(u); }
    public static void clear() { HOLDER.remove(); }
    public static LoginUser get() { return HOLDER.get(); }

    public static LoginUser required() {
        LoginUser u = HOLDER.get();
        if (u == null) throw new BizException(401, "登录状态已过期，请重新登录");
        return u;
    }
    public static Long userId() { return required().getUserId(); }
    public static String username() { LoginUser u = HOLDER.get(); return u == null ? "system" : u.getUsername(); }
}
