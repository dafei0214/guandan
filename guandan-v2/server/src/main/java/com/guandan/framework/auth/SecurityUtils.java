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
    /** 后台数据范围：基地馆长返回其所属基地ID；超级管理员或未绑定基地返回 null（不限） */
    public static Long scopeBaseId() {
        LoginUser u = HOLDER.get();
        if (u == null || !LoginUser.TYPE_ADMIN.equals(u.getUserType()) || u.getPerms().contains("*:*:*")) return null;
        return u.getBaseId();
    }
    public static Long userId() { return required().getUserId(); }
    public static String username() { LoginUser u = HOLDER.get(); return u == null ? "system" : u.getUsername(); }
}
