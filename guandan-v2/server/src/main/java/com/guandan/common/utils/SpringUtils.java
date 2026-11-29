package com.guandan.common.utils;

import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

@Component
public class SpringUtils implements ApplicationContextAware {
    private static ApplicationContext ctx;
    @Override
    public void setApplicationContext(ApplicationContext c) throws BeansException { ctx = c; }
    public static <T> T getBean(Class<T> cls) { return ctx.getBean(cls); }
    public static Object getBean(String name) { return ctx.getBean(name); }
    public static boolean containsBean(String name) { return ctx.containsBean(name); }
}
