package com.guandan.common.annotation;

import java.lang.annotation.*;

/** 通用查询的匹配方式。未标注时：字符串模糊匹配，其它类型精确匹配，时间类型支持 xxxBegin/xxxEnd 区间 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface QueryType {
    Type value();
    enum Type { EQ, LIKE, IGNORE }
}
