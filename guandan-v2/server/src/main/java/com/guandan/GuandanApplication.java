package com.guandan;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * 掼蛋小程序 后端启动类
 */
@EnableAsync
@SpringBootApplication
@MapperScan({"com.guandan.system.mapper", "com.guandan.biz.mapper"})
public class GuandanApplication {
    public static void main(String[] args) {
        System.setProperty("java.awt.headless", "true");
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Shanghai"));
        SpringApplication.run(GuandanApplication.class, args);
        System.out.println("====== 掼蛋小程序服务启动成功 ======");
    }
}
