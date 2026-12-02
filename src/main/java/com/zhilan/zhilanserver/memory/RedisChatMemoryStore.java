package com.zhilan.zhilanserver.memory;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.ChatMessageDeserializer;
import dev.langchain4j.data.message.ChatMessageSerializer;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于 Redis 的会话记忆存储
 * key: chat:memory:{sessionId}
 * value: JSON 序列化的消息列表
 * TTL: 可配置（默认 2 小时）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisChatMemoryStore implements ChatMemoryStore {

    private static final String KEY_PREFIX = "chat:memory:";

    private final StringRedisTemplate stringRedisTemplate;

    @Value("${zhilan.ai.memory-ttl-hours:2}")
    private long memoryTtlHours;


    public List<ChatMessage> getMessages(Object memoryId) {
        String key = KEY_PREFIX + memoryId;
        String json = stringRedisTemplate.opsForValue().get(key);
        if (json == null || json.isBlank()) {
            return new ArrayList<>();
        }
        try {
            return ChatMessageDeserializer.messagesFromJson(json);
        } catch (Exception e) {
            // 反序列化失败（版本升级/数据损坏）→ 丢弃旧记忆，避免整个对话崩掉
            log.warn("[会话记忆] 反序列化失败，已清除 sessionId={}", memoryId, e);
            stringRedisTemplate.delete(key);
            return new ArrayList<>();
        }
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String key = KEY_PREFIX + memoryId;
        String json = ChatMessageSerializer.messagesToJson(messages);
        stringRedisTemplate.opsForValue().set(key, json, Duration.ofHours(memoryTtlHours));
        log.debug("[会话记忆] 已保存 sessionId={} 共 {} 条消息", memoryId, messages.size());
    }


    public void deleteMessages(Object memoryId) {
        stringRedisTemplate.delete(KEY_PREFIX + memoryId);
        log.info("[会话记忆] 已清除 sessionId={}", memoryId);
    }

}
