package com.zhilan.zhilanserver.controller;

import com.zhilan.zhilanserver.memory.RedisChatMemoryStore;
import com.zhilan.zhilanserver.annotation.RateLimit;
import com.zhilan.zhilanserver.assistant.ZhilanAssistant;
import com.zhilan.zhilanserver.common.Result;
import com.zhilan.zhilanserver.dto.ChatRequest;
import com.zhilan.zhilanserver.dto.ChatResponse;
import com.zhilan.zhilanserver.enums.RateLimitDimension;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ZhilanAssistant zhilanAssistant;
    private final RedisChatMemoryStore chatMemoryStore;

    /**
     * 与智能客服对话
     * 限流：同一用户每 60 秒最多 10 次（大模型调用贵，限得严一点）
     */
    @RateLimit(key = "chat", count = 10, window = 60, dimension = RateLimitDimension.IP)
    @PostMapping
    public Result<ChatResponse> chat(@RequestBody @Valid ChatRequest request,
                                     @RequestHeader(value = "X-User-Id", required = false) Long userId) {

        // ① 会话 id：不传就自动生成一个
        String sessionId = request.getSessionId();
        if (sessionId == null || sessionId.isBlank()) {
            sessionId = (userId != null ? "u" + userId + "-" : "guest-")
                    + UUID.randomUUID().toString().substring(0,8);
        }

        long start = System.currentTimeMillis();
        String reply = zhilanAssistant.chat(sessionId, request.getMessage());
        long cost = System.currentTimeMillis() - start;

        log.info("[智能客服] sessionId={} userId={} 耗时={}ms", sessionId, userId, cost);

        return Result.ok(new ChatResponse(sessionId, reply));
    }

    /**
     * 清空会话（开新对话）
     */
    @DeleteMapping("/{sessionId}")
    public Result<Void> clear(@PathVariable String sessionId) {
        chatMemoryStore.deleteMessages(sessionId);
        return Result.ok();
    }
}
