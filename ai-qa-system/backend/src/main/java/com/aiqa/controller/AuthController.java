package com.aiqa.controller;

import com.aiqa.dto.*;
import com.aiqa.entity.User;
import com.aiqa.service.AuthService;
import com.aiqa.service.RedisService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RedisService redisService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.ok(ApiResponse.success("注册成功", response));
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(ApiResponse.success("登录成功", response));
    }

    /**
     * 退出登录 — 将 Token 加入黑名单
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(HttpServletRequest request,
                                                     @AuthenticationPrincipal User user) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            String token = bearerToken.substring(7);
            Long userId = (user != null) ? user.getId() : null;
            authService.logout(token, userId);
        }
        return ResponseEntity.ok(ApiResponse.success("退出成功", null));
    }

    /**
     * Redis 统计信息（在线人数、调用统计等）
     */
    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stats() {
        Map<String, Object> stats = Map.of(
                "onlineUsers", redisService.getOnlineUserCount(),
                "totalLogins", redisService.getStats("total_logins"),
                "totalChats", redisService.getStats("total_chats")
        );
        return ResponseEntity.ok(ApiResponse.success("获取成功", stats));
    }
}
