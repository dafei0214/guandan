package com.guandan.common.annotation;

import java.lang.annotation.*;

/** 字段关联字典类型，用于 Excel 导入导出时“值 <-> 标签”转换 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Dict {
    String value();
}
