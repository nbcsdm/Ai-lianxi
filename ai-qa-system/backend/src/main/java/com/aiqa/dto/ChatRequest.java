package com.aiqa.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatRequest {
    @NotBlank(message = "消息内容不能为空")
    private String message;

    private Long conversationId;  // 为空则创建新对话
}
