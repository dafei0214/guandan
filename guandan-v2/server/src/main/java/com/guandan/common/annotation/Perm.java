package com.guandan.common.annotation;

import java.lang.annotation.*;

/**
 * 权限标识校验。以 "@" 开头表示相对权限，会拼接控制器的权限前缀，如 "@:list" -> "gd:base:list"
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Perm {
    String[] value();
}
