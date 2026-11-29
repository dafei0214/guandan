package com.zhiyi.guandan.common;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface OperLog {
    String module();
    String type() default "操作";
    String summary() default "";
}
