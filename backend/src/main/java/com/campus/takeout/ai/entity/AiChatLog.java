package com.campus.takeout.ai.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 对话日志，对应 docs/database.sql 的 ai_chat_log 表。
 * 用于多轮对话的历史存取，按 user_id + session_id 隔离。
 */
@Data
@TableName("ai_chat_log")
public class AiChatLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String sessionId;

    /** user / assistant */
    private String role;

    private String content;

    /** 助手消息附加数据 JSON（products/clarify），供会话恢复使用；user 行为 null */
    private String meta;

    private LocalDateTime createTime;
}
