package com.guandan.biz.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.guandan.biz.entity.GdKbChunk;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface GdKbChunkMapper extends BaseMapper<GdKbChunk> {

    @Select("""
            SELECT c.*, d.title AS doc_title, d.doc_code AS doc_code,
                   MATCH(c.title, c.content, c.keywords) AGAINST (#{query} IN NATURAL LANGUAGE MODE) AS score
            FROM gd_kb_chunk c
            INNER JOIN gd_kb_doc d ON d.id = c.doc_id AND d.publish_status = 1
            WHERE c.status = 0
              AND (#{rulePack} IS NULL OR #{rulePack} = '' OR #{rulePack} = 'ALL' OR c.rule_pack = #{rulePack} OR c.rule_pack = 'COMMON')
              AND MATCH(c.title, c.content, c.keywords) AGAINST (#{query} IN NATURAL LANGUAGE MODE) > 0
            ORDER BY score DESC, c.id ASC
            LIMIT #{limit}
            """)
    List<GdKbChunk> searchFulltext(@Param("query") String query, @Param("rulePack") String rulePack, @Param("limit") int limit);
}
