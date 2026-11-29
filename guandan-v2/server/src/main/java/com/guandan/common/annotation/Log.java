package com.guandan.common.annotation;

import java.lang.annotation.*;

/** 操作日志 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Log {
    /** 模块标题，为空时取控制器模块名 */
    String title() default "";
    /** 业务类型 */
    BizType type() default BizType.OTHER;
    /** 是否保存请求参数 */
    boolean saveParam() default true;

    enum BizType {
        OTHER(0, "其它"), INSERT(1, "新增"), UPDATE(2, "修改"), DELETE(3, "删除"),
        GRANT(4, "授权"), EXPORT(5, "导出"), IMPORT(6, "导入"), CLEAN(7, "清空"),
        AUDIT(8, "审核"), FORCE(9, "强退");
        public final int code; public final String label;
        BizType(int code, String label) { this.code = code; this.label = label; }
    }
}
