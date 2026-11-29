package com.zhiyi.guandan.util;

public class DanUtil {
    private static final String[] NAMES = {
            "业余一段", "业余二段", "业余三段", "业余四段", "竞技五段",
            "竞技六段", "竞技七段", "竞技八段", "竞技九段", "特级大师"
    };

    public static String getDanName(Integer level) {
        if (level == null || level < 1) return NAMES[0];
        if (level > NAMES.length) return NAMES[NAMES.length - 1];
        return NAMES[level - 1];
    }

    public static int calcDanByPoints(int points) {
        if (points >= 3200) return 10;
        if (points >= 2800) return 9;
        if (points >= 2400) return 8;
        if (points >= 2000) return 7;
        if (points >= 1600) return 6;
        if (points >= 1200) return 5;
        if (points >= 900) return 4;
        if (points >= 600) return 3;
        if (points >= 300) return 2;
        return 1;
    }
}
