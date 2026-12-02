package com.zhilan.zhilanserver.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatRequest {

    /** 会话 id，同一个会话保持同一个 id 才能记住上下文；不传则用 userId 兜底 */
    private String sessionId;

    @NotBlank(message = "消息不能为空")
    private String message;
}
