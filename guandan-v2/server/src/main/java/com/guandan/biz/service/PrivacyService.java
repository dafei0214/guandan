package com.guandan.biz.service;

import com.guandan.biz.entity.GdMember;
import com.guandan.biz.mapper.GdMemberMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 个人隐私设置：按位存储在 gd_member.privacy_flags，置位表示对他人隐藏。
 * 本人始终可见；平台后台不受影响。
 */
@Service
@RequiredArgsConstructor
public class PrivacyService {
    /** 手机号 */
    public static final int PHONE = 1;
    /** 战绩：段位、积分、参赛次数、信用分、比赛记录 */
    public static final int RECORDS = 2;
    /** 照片：陪打相册等 */
    public static final int PHOTOS = 4;
    /** 基本资料：性别、城市 */
    public static final int BASIC = 8;
    /** 禁止陌生人私信 */
    public static final int STRANGER_DM = 16;
    /** 新注册会员默认隐藏手机号 */
    public static final int DEFAULT_FLAGS = PHONE;

    private final GdMemberMapper memberMapper;

    public static boolean hidden(Integer flags, int item) { return ((flags == null ? DEFAULT_FLAGS : flags) & item) != 0; }

    public boolean visible(Long ownerId, int item, Long viewerId) {
        if (ownerId == null) return true;
        if (ownerId.equals(viewerId)) return true;
        GdMember m = memberMapper.selectById(ownerId);
        return m == null || !hidden(m.getPrivacyFlags(), item);
    }

    /** 他人视角下脱敏会员资料（就地修改，返回同一对象） */
    public GdMember mask(GdMember m, Long viewerId) {
        if (m == null || m.getId().equals(viewerId)) return m;
        Integer f = m.getPrivacyFlags();
        m.setPhone(hidden(f, PHONE) ? maskPhone(m.getPhone()) : m.getPhone());
        if (hidden(f, RECORDS)) { m.setRankLevel(null); m.setPoints(null); m.setMatchCount(null); m.setCreditScore(null); }
        if (hidden(f, BASIC)) { m.setGender(null); m.setCity(null); }
        m.setRealName(null);
        return m;
    }

    public static String maskPhone(String p) { return p == null || p.length() < 7 ? null : p.substring(0, 3) + "****" + p.substring(p.length() - 4); }
}
