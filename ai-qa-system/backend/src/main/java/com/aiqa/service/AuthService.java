package com.aiqa.service;

import com.aiqa.dto.*;
import com.aiqa.entity.User;
import com.aiqa.repository.UserRepository;
import com.aiqa.security.JwtTokenProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RedisService redisService;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("用户名已存在");
        }

        if (request.getEmail() != null && userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("邮箱已被注册");
        }

        User user = User.builder()
                .username(request.getUsername())
                .password(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .nickname(request.getNickname() != null ? request.getNickname() : request.getUsername())
                .build();

        user = userRepository.save(user);

        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getId());

        // ★ 标记用户在线
        redisService.setUserOnline(user.getId());

        return AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .nickname(user.getNickname())
                .userId(user.getId())
                .build();
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("用户名或密码错误"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }

        String token = jwtTokenProvider.generateToken(user.getUsername(), user.getId());

        // ★ 标记用户在线
        redisService.setUserOnline(user.getId());
        // ★ 统计登录次数
        redisService.incrementStats("total_logins");

        return AuthResponse.builder()
                .token(token)
                .username(user.getUsername())
                .nickname(user.getNickname())
                .userId(user.getId())
                .build();
    }

    /**
     * 退出登录 — 将 Token 加入 Redis 黑名单
     */
    public void logout(String token, Long userId) {
        long remainingSeconds = jwtTokenProvider.getTokenRemainingSeconds(token);
        if (remainingSeconds > 0) {
            redisService.blacklistToken(token, remainingSeconds);
        }
        // ★ 标记用户离线
        redisService.setUserOffline(userId);
    }
}
