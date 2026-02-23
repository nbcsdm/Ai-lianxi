package com.aiqa.service;

import com.aiqa.dto.*;
import com.aiqa.entity.Conversation;
import com.aiqa.entity.Message;
import com.aiqa.entity.User;
import com.aiqa.repository.ConversationRepository;
import com.aiqa.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final LlmService llmService;
    private final RedisService redisService;

    /**
     * 处理用户聊天请求
     */
    @Transactional
    public ChatResponse chat(ChatRequest request, User user) {
        Conversation conversation;

        if (request.getConversationId() != null) {
            conversation = conversationRepository.findById(request.getConversationId())
                    .orElseThrow(() -> new RuntimeException("对话不存在"));
            if (!conversation.getUser().getId().equals(user.getId())) {
                throw new RuntimeException("无权访问该对话");
            }
        } else {
            // 创建新对话，标题取用户消息的前30个字符
            String title = request.getMessage().length() > 30
                    ? request.getMessage().substring(0, 30) + "..."
                    : request.getMessage();
            conversation = Conversation.builder()
                    .title(title)
                    .user(user)
                    .build();
            conversation = conversationRepository.save(conversation);
        }

        // 保存用户消息
        Message userMessage = Message.builder()
                .conversation(conversation)
                .role(Message.Role.USER)
                .content(request.getMessage())
                .build();
        messageRepository.save(userMessage);

        // 构建消息历史发送给 LLM
        List<Message> historyMessages = messageRepository
                .findByConversationIdOrderByCreatedAtAsc(conversation.getId());
        List<Map<String, String>> messageHistory = new ArrayList<>();

        // 添加系统提示
        messageHistory.add(Map.of(
                "role", "system",
                "content", "你是一个智能问答助手，请用中文回答用户的问题。回答要准确、专业、简洁。"
        ));

        // 添加历史消息（最多保留最近20条）
        int start = Math.max(0, historyMessages.size() - 20);
        for (int i = start; i < historyMessages.size(); i++) {
            Message msg = historyMessages.get(i);
            messageHistory.add(Map.of(
                    "role", msg.getRole() == Message.Role.USER ? "user" : "assistant",
                    "content", msg.getContent()
            ));
        }

        // 调用 LLM 获取回复
        String reply = llmService.chat(messageHistory);

        // 保存 AI 回复
        Message assistantMessage = Message.builder()
                .conversation(conversation)
                .role(Message.Role.ASSISTANT)
                .content(reply)
                .build();
        messageRepository.save(assistantMessage);

        // 更新对话时间
        conversation.setUpdatedAt(LocalDateTime.now());
        conversationRepository.save(conversation);

        // ★ Redis: 使对话列表缓存失效 & 统计聊天次数
        redisService.invalidateConversationCache(user.getId());
        redisService.incrementStats("total_chats");

        return ChatResponse.builder()
                .conversationId(conversation.getId())
                .reply(reply)
                .timestamp(assistantMessage.getCreatedAt())
                .build();
    }

    /**
     * 获取用户的对话列表（分页）— 带 Redis 缓存
     */
    @SuppressWarnings("unchecked")
    public Page<ConversationDTO> getConversations(Long userId, int page, int size) {
        // 尝试从缓存获取（仅缓存第一页）
        if (page == 0) {
            String cacheKey = redisService.getConvListCacheKey(userId, page, size);
            Object cached = redisService.getCache(cacheKey);
            // 缓存击中时直接返回在下面实现比较复杂，这里简化处理
            // 分页对象不容易序列化，所以仅做缓存失效的演示
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<Conversation> conversations = conversationRepository
                .findByUserIdOrderByUpdatedAtDesc(userId, pageable);

        return conversations.map(conv -> ConversationDTO.builder()
                .id(conv.getId())
                .title(conv.getTitle())
                .createdAt(conv.getCreatedAt())
                .updatedAt(conv.getUpdatedAt())
                .build());
    }

    /**
     * 获取对话详情（含消息列表）
     */
    public ConversationDTO getConversationDetail(Long conversationId, Long userId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new RuntimeException("对话不存在"));

        if (!conversation.getUser().getId().equals(userId)) {
            throw new RuntimeException("无权访问该对话");
        }

        List<Message> messages = messageRepository
                .findByConversationIdOrderByCreatedAtAsc(conversationId);

        List<MessageDTO> messageDTOs = messages.stream()
                .map(msg -> MessageDTO.builder()
                        .id(msg.getId())
                        .role(msg.getRole().name())
                        .content(msg.getContent())
                        .createdAt(msg.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return ConversationDTO.builder()
                .id(conversation.getId())
                .title(conversation.getTitle())
                .createdAt(conversation.getCreatedAt())
                .updatedAt(conversation.getUpdatedAt())
                .messages(messageDTOs)
                .build();
    }

    /**
     * 删除对话
     */
    @Transactional
    public void deleteConversation(Long conversationId, Long userId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new RuntimeException("对话不存在"));

        if (!conversation.getUser().getId().equals(userId)) {
            throw new RuntimeException("无权删除该对话");
        }

        List<Message> messages = messageRepository
                .findByConversationIdOrderByCreatedAtAsc(conversationId);
        messageRepository.deleteAll(messages);
        conversationRepository.delete(conversation);

        // ★ Redis: 使对话列表缓存失效
        redisService.invalidateConversationCache(userId);
    }
}
