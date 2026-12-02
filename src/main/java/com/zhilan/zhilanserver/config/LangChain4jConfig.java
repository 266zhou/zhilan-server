package com.zhilan.zhilanserver.config;

import com.zhilan.zhilanserver.memory.RedisChatMemoryStore;
import com.zhilan.zhilanserver.assistant.ZhilanAssistant;
import com.zhilan.zhilanserver.tools.ShopAssistantTools;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Bean;

import java.time.Duration;


@Slf4j
@Configuration
public class LangChain4jConfig {

    @Value("${zhilan.ai.api-key}")
    private String apiKey;

    @Value("${zhilan.ai.base-url}")
    private String baseUrl;

    @Value("${zhilan.ai.model}")
    private String modelName;

    @Value("${zhilan.ai.timeout-seconds:60}")
    private long timeoutSeconds;

    /**
     * 聊天模型：阿里云百炼（OpenAI 兼容模式）
     */
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(0.7)                   // 0=严谨 1=发散，客服场景 0.7 合适
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .logRequests(true)                  // 打印请求（调试用，上线可关）
                .logResponses(true)                 // 打印响应
                .build();
    }

    @PostConstruct
    public void checkApiKey() {
        if (apiKey == null || apiKey.isBlank()) {
            log.error("==========================================================");
            log.error("[AI] ⚠️ 未配置 API Key！");
            log.error("[AI] 请设置环境变量 DEEPSEEK_API_KEY（setx DEEPSEEK_API_KEY \"sk-xxx\"）");
            log.error("[AI] 设置后需要【完全关闭并重启 IDEA】");
            log.error("==========================================================");
            return;
        }
        String masked = apiKey.length() > 10
                ? apiKey.substring(0, 6) + "****" + apiKey.substring(apiKey.length() - 4)
                : "****";
        log.info("[AI] API Key 已加载：{}  model={}", masked, modelName);
    }

    /**
     * 智能客服助手：把 模型 + 记忆 + 工具 组装起来
     */
    @Bean
    public ZhilanAssistant zhilanAssistant(ChatLanguageModel chatLanguageModel,
                                           RedisChatMemoryStore chatMemoryStore,
                                           ShopAssistantTools shopAssistantTools) {
        return AiServices.builder(ZhilanAssistant.class)
                .chatLanguageModel(chatLanguageModel)
                // 会话记忆：每个 sessionId 独立一份，最多保留 20 条消息
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.builder()
                        .id(memoryId)
                        .maxMessages(20)
                        .chatMemoryStore(chatMemoryStore)
                        .build())
                // 工具：模型可以调用这里面的 @Tool 方法
                .tools(shopAssistantTools)
                .build();
    }
}
