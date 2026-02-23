package com.aiqa.controller;

import com.aiqa.dto.*;
import com.aiqa.entity.User;
import com.aiqa.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    /**
     * 发送消息并获取 AI 回复
     */
    @PostMapping("/send")
    public ResponseEntity<ApiResponse<ChatResponse>> sendMessage(
            @Valid @RequestBody ChatRequest request,
            Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        ChatResponse response = chatService.chat(request, user);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 获取用户的对话列表（分页）
     */
    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<Page<ConversationDTO>>> getConversations(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        Page<ConversationDTO> conversations = chatService.getConversations(user.getId(), page, size);
        return ResponseEntity.ok(ApiResponse.success(conversations));
    }

    /**
     * 获取对话详情
     */
    @GetMapping("/conversations/{id}")
    public ResponseEntity<ApiResponse<ConversationDTO>> getConversationDetail(
            @PathVariable Long id,
            Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        ConversationDTO conversation = chatService.getConversationDetail(id, user.getId());
        return ResponseEntity.ok(ApiResponse.success(conversation));
    }

    /**
     * 删除对话
     */
    @DeleteMapping("/conversations/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteConversation(
            @PathVariable Long id,
            Authentication authentication) {
        User user = (User) authentication.getPrincipal();
        chatService.deleteConversation(id, user.getId());
        return ResponseEntity.ok(ApiResponse.success("删除成功", null));
    }
}
