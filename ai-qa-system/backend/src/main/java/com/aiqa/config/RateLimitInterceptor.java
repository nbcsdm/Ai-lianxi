package com.aiqa.config;

import com.aiqa.entity.User;
import com.aiqa.service.RedisService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Map;

/**
 * API 限流拦截器
 *
 * 使用 Redis 固定窗口计数器实现：
 * - 聊天接口：每分钟最多 10 次请求
 * - 通用接口：每分钟最多 60 次请求
 *
 * 原理：每个用户+操作 对应一个 Redis Key，设置过期时间作为窗口。
 * 每次请求 INCR 计数，超过阈值返回 429 Too Many Requests。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    private final RedisService redisService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof User)) {
            return true; // 未认证的请求交给 Security 处理
        }

        User user = (User) authentication.getPrincipal();
        String path = request.getRequestURI();

        // 根据路径判断限流策略
        String action;
        int maxRequests;
        int windowSeconds;

        if (path.contains("/api/chat/send")) {
            // 聊天发送：每分钟最多 10 次（AI 调用成本高）
            action = "chat";
            maxRequests = 10;
            windowSeconds = 60;
        } else {
            // 其他接口：每分钟最多 60 次
            action = "general";
            maxRequests = 60;
            windowSeconds = 60;
        }

        if (!redisService.tryAcquire(user.getId(), action, maxRequests, windowSeconds)) {
            // 被限流，返回 429
            response.setStatus(429);
            response.setContentType("application/json;charset=UTF-8");

            long remaining = redisService.getRemainingRequests(user.getId(), action, maxRequests);

            Map<String, Object> errorBody = Map.of(
                    "success", false,
                    "message", "请求太频繁，请稍后再试",
                    "data", Map.of(
                            "retryAfterSeconds", windowSeconds,
                            "remaining", remaining
                    )
            );

            response.getWriter().write(new ObjectMapper().writeValueAsString(errorBody));
            return false;
        }

        // 刷新用户在线状态
        redisService.setUserOnline(user.getId());

        return true;
    }
}
