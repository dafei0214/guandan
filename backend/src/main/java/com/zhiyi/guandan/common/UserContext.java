package com.zhiyi.guandan.common;

import lombok.Data;
import java.util.Collections;
import java.util.Set;

public class UserContext {
    private static final ThreadLocal<LoginUser> HOLDER = new ThreadLocal<>();

    public static void set(LoginUser user) {
        HOLDER.set(user);
    }

    public static LoginUser get() {
        return HOLDER.get();
    }

    public static Long getUserId() {
        LoginUser u = HOLDER.get();
        return u != null ? u.getUserId() : null;
    }

    public static String getUsername() {
        LoginUser u = HOLDER.get();
        return u != null ? u.getUsername() : "anonymous";
    }

    public static String getNickname() {
        LoginUser u = HOLDER.get();
        return u != null ? u.getNickname() : "游客";
    }

    public static void clear() {
        HOLDER.remove();
    }

    @Data
    public static class LoginUser {
        private Long userId;
        private String username;
        private String nickname;
        private String tokenId;
        private boolean superAdmin;
        private Set<String> roleCodes = Collections.emptySet();
        private Set<String> permissions = Collections.emptySet();
    }
}
