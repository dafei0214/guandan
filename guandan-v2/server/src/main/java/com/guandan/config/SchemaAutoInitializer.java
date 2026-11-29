package com.guandan.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.ResultSet;

/**
 * 首次启动自动建库：数据源创建后检测 sys_user 表是否存在，不存在则执行内置脚本 db/guandan.sql
 * （建表 + 字典 + 菜单权限 + 参数 + 定时任务 + 演示数据）。已有数据时不做任何改动。
 * 通过 guandan.db.auto-init=false 关闭。
 */
@Slf4j
@Component
public class SchemaAutoInitializer implements BeanPostProcessor {
    private final Environment env;
    private volatile boolean done = false;

    public SchemaAutoInitializer(Environment env) { this.env = env; }

    @Override
    public Object postProcessAfterInitialization(Object bean, String beanName) {
        if (!done && bean instanceof DataSource ds) {
            done = true;
            if (env.getProperty("guandan.db.auto-init", Boolean.class, true)) init(ds);
        }
        return bean;
    }

    private void init(DataSource ds) {
        ClassPathResource script = new ClassPathResource("db/guandan.sql");
        if (!script.exists()) return;
        try (Connection c = ds.getConnection()) {
            try (ResultSet rs = c.getMetaData().getTables(c.getCatalog(), null, "sys_user", new String[]{"TABLE"})) {
                if (rs.next()) return;
            }
            log.warn("检测到数据库为空，开始自动初始化表结构与基础数据（db/guandan.sql）...");
            String sql = new String(script.getInputStream().readAllBytes(), StandardCharsets.UTF_8)
                    .replaceAll("(?im)^\\s*(CREATE DATABASE|USE )[^;]*;", "");
            ScriptUtils.executeSqlScript(c, new EncodedResource(new org.springframework.core.io.ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
            log.warn("数据库自动初始化完成，默认管理员 admin / admin123，请登录后立即修改密码");
        } catch (Exception e) {
            log.error("数据库自动初始化失败，请手动执行 sql/guandan.sql：{}", e.getMessage());
        }
    }
}
