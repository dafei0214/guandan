package com.guandan.common.utils;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableFieldInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfo;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.guandan.common.annotation.QueryType;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 通用条件构造：
 * 字符串字段默认模糊匹配，数值/枚举精确匹配；时间字段使用 xxxBegin / xxxEnd 区间；
 * 排序参数 orderBy（字段名，驼峰）+ order（asc/desc），默认按创建时间倒序。字段名严格白名单校验，防止 SQL 注入。
 */
public final class QueryUtils {
    private QueryUtils() {}

    public static <T> QueryWrapper<T> build(Class<T> cls, Map<String, String> params) {
        QueryWrapper<T> qw = new QueryWrapper<>();
        TableInfo info = TableInfoHelper.getTableInfo(cls);
        if (info == null) return qw;
        String idVal = params.get("id");
        if (notBlank(idVal)) qw.eq(info.getKeyColumn(), idVal.trim());
        for (TableFieldInfo f : info.getFieldList()) {
            Field field = f.getField();
            QueryType qt = field.getAnnotation(QueryType.class);
            if (qt != null && qt.value() == QueryType.Type.IGNORE) continue;
            String prop = f.getProperty();
            Class<?> type = f.getPropertyType();
            if (type == LocalDateTime.class || type == LocalDate.class) {
                String b = params.get(prop + "Begin"), e = params.get(prop + "End");
                if (notBlank(b)) qw.ge(f.getColumn(), type == LocalDateTime.class && b.length() == 10 ? b + " 00:00:00" : b);
                if (notBlank(e)) qw.le(f.getColumn(), type == LocalDateTime.class && e.length() == 10 ? e + " 23:59:59" : e);
                continue;
            }
            String v = params.get(prop);
            if (!notBlank(v)) continue;
            boolean like = type == String.class && (qt == null || qt.value() == QueryType.Type.LIKE);
            if (like) qw.like(f.getColumn(), v.trim());
            else if (v.contains(",") && type != String.class) qw.in(f.getColumn(), (Object[]) v.split(","));
            else qw.eq(f.getColumn(), v.trim());
        }
        // 公共时间字段
        String cb = params.get("createTimeBegin"), ce = params.get("createTimeEnd");
        if (hasColumn(info, "create_time")) {
            if (notBlank(cb)) qw.ge("create_time", cb.length() == 10 ? cb + " 00:00:00" : cb);
            if (notBlank(ce)) qw.le("create_time", ce.length() == 10 ? ce + " 23:59:59" : ce);
        }
        applyOrder(qw, info, params);
        return qw;
    }

    public static <T> void applyOrder(QueryWrapper<T> qw, TableInfo info, Map<String, String> params) {
        String orderBy = params.get("orderBy");
        boolean asc = "asc".equalsIgnoreCase(params.get("order")) || "ascending".equalsIgnoreCase(params.get("order"));
        String col = null;
        if (notBlank(orderBy)) {
            if ("id".equals(orderBy)) col = info.getKeyColumn();
            else for (TableFieldInfo f : info.getFieldList()) if (f.getProperty().equals(orderBy)) { col = f.getColumn(); break; }
        }
        if (col != null) {
            qw.orderBy(true, asc, col);
            if (!col.equals(info.getKeyColumn())) qw.orderByDesc(info.getKeyColumn());
        } else if (hasColumn(info, "create_time")) {
            qw.orderByDesc("create_time").orderByDesc(info.getKeyColumn());
        } else {
            qw.orderByDesc(info.getKeyColumn());
        }
    }

    public static boolean hasColumn(TableInfo info, String column) {
        for (TableFieldInfo f : info.getFieldList()) if (f.getColumn().equals(column)) return true;
        return false;
    }

    public static boolean notBlank(String s) { return s != null && !s.isBlank(); }
}
