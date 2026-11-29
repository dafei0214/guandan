package com.zhiyi.guandan;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.zhiyi.guandan.mapper")
public class GuandanApplication {
    public static void main(String[] args) {
        SpringApplication.run(GuandanApplication.class, args);
    }
}
