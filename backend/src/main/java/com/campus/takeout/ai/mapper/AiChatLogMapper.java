package com.campus.takeout.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.takeout.ai.entity.AiChatLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AiChatLogMapper extends BaseMapper<AiChatLog> {

    /**
     * 会话摘要：每个会话取最后一条消息（按最大 id），按最近倒序。
     * 用于前端「自动恢复最近会话」与会话列表展示。
     */
    @Select("SELECT l.session_id AS sessionId, l.content AS content, l.create_time AS createTime, t.cnt AS messageCount "
            + "FROM ai_chat_log l "
            + "JOIN (SELECT session_id, MAX(id) AS maxId, COUNT(*) AS cnt FROM ai_chat_log "
            + "      WHERE user_id = #{userId} GROUP BY session_id) t ON l.id = t.maxId "
            + "ORDER BY l.id DESC LIMIT #{limit}")
    List<SessionRow> selectSessionSummaries(@Param("userId") Long userId, @Param("limit") int limit);

    /** 指定会话的最近 N 条消息（按 id 正序），会话按 user_id 隔离防越权 */
    @Select("SELECT id, user_id, session_id, role, content, meta, create_time FROM ("
            + "SELECT id, user_id, session_id, role, content, meta, create_time FROM ai_chat_log "
            + "WHERE user_id = #{userId} AND session_id = #{sessionId} "
            + "ORDER BY id DESC LIMIT #{limit}) t ORDER BY id ASC")
    List<AiChatLog> selectRecentMessages(@Param("userId") Long userId,
                                         @Param("sessionId") String sessionId,
                                         @Param("limit") int limit);

    /** 会话摘要查询结果行 */
    record SessionRow(String sessionId, String content, LocalDateTime createTime, Long messageCount) {
    }
}
