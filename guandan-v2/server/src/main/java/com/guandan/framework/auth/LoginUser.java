package com.guandan.framework.auth;

import lombok.Data;
import java.util.HashSet;
import java.util.Set;

/** 登录用户信息（缓存于 Redis） */
@Data
public class LoginUser {
    public static final String TYPE_ADMIN = "admin";
    public static final String TYPE_APP = "app";

    private String token;
    /** admin=后台用户 app=小程序/H5 会员 */
    private String userType;
    private Long userId;
    private String username;
    private String nickname;
    /** 基地馆长账号所属基地（数据范围），为空表示不限 */
    private Long baseId;
    private Set<String> roles = new HashSet<>();
    private Set<String> perms = new HashSet<>();
    private long loginTime;
    private long expireTime;
    private boolean rememberMe;
    private String ip;
    private String browser;
    private String os;

    public boolean isAdmin() { return roles != null && roles.contains("admin"); }
}
