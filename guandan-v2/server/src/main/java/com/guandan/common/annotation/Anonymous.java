package com.guandan.common.annotation;

import java.lang.annotation.*;

/** 匿名访问（无需登录） */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Anonymous {}
