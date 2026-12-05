package com.guandan.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.guandan.framework.auth.SecurityUtils;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;

@Configuration
public class MybatisPlusConfig {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor i = new MybatisPlusInterceptor();
        PaginationInnerInterceptor p = new PaginationInnerInterceptor(DbType.MYSQL);
        // 全局单页上限收敛至 500，防止未显式截断 pageSize 的分页接口被大页参数拖垮
        p.setMaxLimit(500L);
        i.addInnerInterceptor(p);
        return i;
    }

    /** 自动填充创建/更新信息 */
    @Bean
    public MetaObjectHandler metaObjectHandler() {
        return new MetaObjectHandler() {
            @Override
            public void insertFill(MetaObject m) {
                LocalDateTime now = LocalDateTime.now();
                strictInsertFill(m, "createTime", LocalDateTime.class, now);
                strictInsertFill(m, "updateTime", LocalDateTime.class, now);
                strictInsertFill(m, "createBy", String.class, SecurityUtils.username());
                strictInsertFill(m, "updateBy", String.class, SecurityUtils.username());
            }
            @Override
            public void updateFill(MetaObject m) {
                setFieldValByName("updateTime", LocalDateTime.now(), m);
                setFieldValByName("updateBy", SecurityUtils.username(), m);
            }
        };
    }
}
