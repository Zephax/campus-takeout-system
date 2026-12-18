package com.campus.takeout.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * AI 服务配置。
 * <p>
 * 密钥只允许通过环境变量 AI_API_KEY 注入，代码与仓库中不保存真实密钥；
 * api-key 为空时自动跳过远程大模型，全部走本地规则，功能不受影响。
 */
@Data
@Component
@ConfigurationProperties(prefix = "campus.ai")
public class AiProperties {

    /** OpenAI 兼容接口地址，例如 https://api.deepseek.com/v1 */
    private String baseUrl = "https://api.openai.com/v1";

    /** 环境变量 AI_API_KEY，为空表示不启用远程模型 */
    private String apiKey = "";

    /** 模型名，环境变量 AI_MODEL 覆盖 */
    private String model = "gpt-4o-mini";

    /** 远程调用超时；超时或异常一律降级为规则结果，不阻断点餐 */
    private Duration timeout = Duration.ofSeconds(5);

    /** 意图解析模式：RULE_ONLY 纯规则 / RULE_FIRST 规则优先（默认）/ LLM_FIRST 大模型优先 */
    private String intentMode = "RULE_FIRST";

    /** 多轮对话最多携带的历史条数（约 3 轮），控制 token 成本 */
    private int historySize = 6;

    /** AI 对话日志保留天数，<=0 表示不清理 */
    private int historyRetentionDays = 30;

    /** 流式输出的总时长上限（连接与首 token 仍用 timeout），超时后停止流式并以规则话术收尾 */
    private Duration streamTimeout = Duration.ofSeconds(30);
}
