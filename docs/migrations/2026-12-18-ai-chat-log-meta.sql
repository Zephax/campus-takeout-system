-- =============================================================================
-- AI 会话持久化迁移脚本
-- ai_chat_log 补 meta 列：助手消息附加数据 JSON（products/clarify），
-- 供前端切换页面/刷新后恢复历史对话（含推荐卡片）。
-- 仅执行一次；新建环境 database.sql 已包含该列，无需执行本脚本。
-- =============================================================================

ALTER TABLE ai_chat_log
    ADD COLUMN meta TEXT NULL COMMENT '助手消息附加数据 JSON（products/clarify）' AFTER content;
