package com.guandan.config;

import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import org.springframework.boot.autoconfigure.jackson.Jackson2ObjectMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigInteger;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** 时间统一格式化为 yyyy-MM-dd HH:mm:ss */
@Configuration
public class JacksonConfig {
    public static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    public static final DateTimeFormatter D = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Bean
    public Jackson2ObjectMapperBuilderCustomizer jacksonCustomizer() {
        return b -> b
                .serializerByType(LocalDateTime.class, new LocalDateTimeSerializer(DT))
                .deserializerByType(LocalDateTime.class, new LocalDateTimeDeserializer(DT))
                .serializerByType(LocalDate.class, new LocalDateSerializer(D))
                .deserializerByType(LocalDate.class, new LocalDateDeserializer(D))
                .serializerByType(BigInteger.class, ToStringSerializer.instance);
    }
}
