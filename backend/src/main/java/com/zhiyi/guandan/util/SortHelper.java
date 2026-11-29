package com.zhiyi.guandan.util;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import java.util.Map;

/**
 * 统一安全字段排序助手（所有列表默认按 create_time 降序）
 */
public class SortHelper {
    public static <T> void applySort(QueryWrapper<T> wrapper, String sortField, String sortOrder,
                                     Map<String, String> allowedColumnMap) {
        String column = "create_time";
        if (sortField != null && !sortField.isBlank() && allowedColumnMap != null) {
            String mapped = allowedColumnMap.get(sortField);
            if (mapped != null) {
                column = mapped;
            }
        }
        boolean isAsc = "asc".equalsIgnoreCase(sortOrder) || "ascending".equalsIgnoreCase(sortOrder);
        if (isAsc) {
            wrapper.orderByAsc(column).orderByDesc("id");
        } else {
            wrapper.orderByDesc(column).orderByDesc("id");
        }
    }
}
