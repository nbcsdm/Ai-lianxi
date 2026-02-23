package com.aiqa.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class LlmService {

    private final WebClient.Builder webClientBuilder;

    @Value("${llm.api.provider:openai}")
    private String provider;

    @Value("${llm.api.url}")
    private String apiUrl;

    @Value("${llm.api.key}")
    private String apiKey;

    @Value("${llm.api.model}")
    private String model;

    @Value("${llm.api.max-tokens}")
    private int maxTokens;

    @Value("${llm.api.temperature}")
    private double temperature;

    /**
     * 调用 LLM API 获取回复
     * 支持 OpenAI / Ollama / Claude 三种格式
     */
    public String chat(List<Map<String, String>> messageHistory) {
        try {
            if ("claude".equalsIgnoreCase(provider)) {
                return chatWithClaude(messageHistory);
            } else {
                return chatWithOpenAI(messageHistory);
            }
        } catch (Exception e) {
            return "AI 服务调用出错: " + e.getMessage() + "。请检查 API 配置或稍后重试。";
        }
    }

    /**
     * OpenAI / Ollama 兼容格式
     */
    private String chatWithOpenAI(List<Map<String, String>> messageHistory) {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", messageHistory,
                "max_tokens", maxTokens,
                "temperature", temperature
        );

        Map response = webClientBuilder.build()
                .post()
                .uri(apiUrl)
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        if (response != null && response.containsKey("choices")) {
            List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
            if (!choices.isEmpty()) {
                Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                return (String) message.get("content");
            }
        }
        return "抱歉，AI 暂时无法回复，请稍后重试。";
    }

    /**
     * Anthropic Claude Messages API 格式
     * POST https://api.anthropic.com/v1/messages
     */
    private String chatWithClaude(List<Map<String, String>> messageHistory) {
        // 提取 system 消息
        String systemPrompt = messageHistory.stream()
                .filter(m -> "system".equals(m.get("role")))
                .map(m -> m.get("content"))
                .collect(Collectors.joining("\n"));

        // 构建 messages（排除 system 角色，Claude 要求 system 放顶层字段）
        List<Map<String, String>> claudeMessages = messageHistory.stream()
                .filter(m -> !"system".equals(m.get("role")))
                .collect(Collectors.toList());

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        requestBody.put("max_tokens", maxTokens);
        requestBody.put("temperature", temperature);
        requestBody.put("messages", claudeMessages);
        if (!systemPrompt.isEmpty()) {
            requestBody.put("system", systemPrompt);
        }

        Map response = webClientBuilder.build()
                .post()
                .uri(apiUrl)
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(Map.class)
                .block();

        if (response != null && response.containsKey("content")) {
            List<Map<String, Object>> content = (List<Map<String, Object>>) response.get("content");
            if (!content.isEmpty()) {
                return (String) content.get(0).get("text");
            }
        }
        return "抱歉，AI 暂时无法回复，请稍后重试。";
    }
}
