package com.guandan.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.guandan.biz.entity.GdMatchMember;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

public interface GdMatchMemberMapper extends BaseMapper<GdMatchMember> {
    /** 常约牌友：与该会员一起参加过（未取消）约局的会员及同局次数 */
    @Select("SELECT b.member_id AS memberId, COUNT(*) AS games, MAX(m.start_time) AS lastTime FROM gd_match_member a " +
            "JOIN gd_match_member b ON a.match_id = b.match_id AND b.member_id <> a.member_id AND b.status = 0 " +
            "JOIN gd_match m ON m.id = a.match_id AND m.status <> 3 " +
            "WHERE a.member_id = #{memberId} AND a.status = 0 GROUP BY b.member_id ORDER BY games DESC, lastTime DESC LIMIT #{limit}")
    List<Map<String, Object>> partners(@Param("memberId") Long memberId, @Param("limit") int limit);

    /** 战绩统计：已开局且未取消的约局 */
    @Select("SELECT COUNT(*) AS games, IFNULL(SUM(a.result = 1),0) AS wins, IFNULL(SUM(a.result = 2),0) AS loses, IFNULL(SUM(a.result = 3),0) AS draws, " +
            "IFNULL(SUM(a.attend = 2),0) AS noShows FROM gd_match_member a JOIN gd_match m ON m.id = a.match_id " +
            "WHERE a.member_id = #{memberId} AND a.status = 0 AND m.status <> 3 AND m.start_time < NOW()")
    Map<String, Object> stats(@Param("memberId") Long memberId);
}
