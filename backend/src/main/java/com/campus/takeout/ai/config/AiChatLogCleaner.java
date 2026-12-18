package com.campus.takeout.ai.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.takeout.ai.entity.AiChatLog;
import com.campus.takeout.ai.mapper.AiChatLogMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.LocalDateTime;

/**
 * AI 对话日志的定期清理。
 * <p>
 * 多轮会话历史随使用不断累积，按保留天数（campus.ai.history-retention-days）定时删除过期记录，
 * 避免 ai_chat_log 无限增长。保留天数 <=0 时不清理。
 */
@Configuration
@EnableScheduling
public class AiChatLogCleaner {

    private static final Logger log = LoggerFactory.getLogger(AiChatLogCleaner.class);

    private final AiChatLogMapper chatLogMapper;
    private final AiProperties properties;

    public AiChatLogCleaner(AiChatLogMapper chatLogMapper, AiProperties properties) {
        this.chatLogMapper = chatLogMapper;
        this.properties = properties;
    }

    /** 每天凌晨 3 点清理超过保留期的对话日志 */
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanupExpired() {
        int days = properties.getHistoryRetentionDays();
        if (days <= 0) {
            return;
        }
        LocalDateTime cutoff = LocalDateTime.now().minusDays(days);
        try {
            LambdaQueryWrapper<AiChatLog> wrapper = new LambdaQueryWrapper<AiChatLog>()
                    .lt(AiChatLog::getCreateTime, cutoff);
            int deleted = chatLogMapper.delete(wrapper);
            if (deleted > 0) {
                log.info("清理过期 AI 对话日志 {} 条（保留 {} 天）", deleted, days);
            }
        } catch (Exception e) {
            log.warn("AI 对话日志清理失败：{}", e.getMessage());
        }
    }
}
