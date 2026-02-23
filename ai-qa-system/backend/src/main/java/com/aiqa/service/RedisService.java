package com.aiqa.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Redis 服务类 — 封装所有 Redis 操作
 *
 * 实现四大功能：
 * 1. JWT Token 黑名单（退出登录即时失效）
 * 2. API 限流（滑动窗口计数器）
 * 3. 对话列表缓存（减少 DB 查询）
 * 4. 用户在线状态追踪
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedisService {

    private final StringRedisTemplate redisTemplate;

    // ==================== Key 前缀常量 ====================
    private static final String TOKEN_BLACKLIST_PREFIX = "token:blacklist:";
    private static final String RATE_LIMIT_PREFIX = "rate:limit:";
    private static final String USER_ONLINE_PREFIX = "user:online:";
    private static final String CACHE_CONV_LIST_PREFIX = "cache:conv:list:";
    private static final String STATS_PREFIX = "stats:";

    // ==================== 1. JWT Token 黑名单 ====================

    /**
     * 将 Token 加入黑名单
     * 退出登录时调用，Token 在过期时间内被标记为无效
     *
     * @param token      JWT Token
     * @param expSeconds Token 剩余有效期（秒）
     */
    public void blacklistToken(String token, long expSeconds) {
        String key = TOKEN_BLACKLIST_PREFIX + token;
        redisTemplate.opsForValue().set(key, "blacklisted", expSeconds, TimeUnit.SECONDS);
        log.info("Token 已加入黑名单，{}秒后自动清除", expSeconds);
    }

    /**
     * 检查 Token 是否在黑名单中
     */
    public boolean isTokenBlacklisted(String token) {
        String key = TOKEN_BLACKLIST_PREFIX + token;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    // ==================== 2. API 限流 ====================

    /**
     * 检查并执行限流
     * 使用固定窗口计数器算法
     *
     * @param userId       用户 ID
     * @param action       操作类型（如 "chat", "login"）
     * @param maxRequests  窗口内最大请求数
     * @param windowSeconds 时间窗口（秒）
     * @return true = 允许通过，false = 被限流
     */
    public boolean tryAcquire(Long userId, String action, int maxRequests, int windowSeconds) {
        String key = RATE_LIMIT_PREFIX + action + ":" + userId;

        Long count = redisTemplate.opsForValue().increment(key);

        if (count != null && count == 1) {
            // 第一次请求，设置过期时间
            redisTemplate.expire(key, windowSeconds, TimeUnit.SECONDS);
        }

        if (count != null && count > maxRequests) {
            log.warn("用户 {} 操作 {} 被限流，当前次数: {}/{}", userId, action, count, maxRequests);
            return false;
        }

        return true;
    }

    /**
     * 获取用户剩余请求次数
     */
    public long getRemainingRequests(Long userId, String action, int maxRequests) {
        String key = RATE_LIMIT_PREFIX + action + ":" + userId;
        String countStr = redisTemplate.opsForValue().get(key);
        long count = countStr != null ? Long.parseLong(countStr) : 0;
        return Math.max(0, maxRequests - count);
    }

    // ==================== 3. 缓存操作 ====================

    /**
     * 存入缓存
     */
    public void setCache(String key, String value, long timeoutSeconds) {
        redisTemplate.opsForValue().set(key, value, timeoutSeconds, TimeUnit.SECONDS);
    }

    /**
     * 获取缓存
     */
    public String getCache(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 删除缓存
     */
    public void deleteCache(String key) {
        redisTemplate.delete(key);
    }

    /**
     * 清除用户的对话列表缓存
     */
    public void invalidateConversationCache(Long userId) {
        // 删除所有分页的缓存
        var keys = redisTemplate.keys(CACHE_CONV_LIST_PREFIX + userId + ":*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
            log.debug("已清除用户 {} 的对话列表缓存，共 {} 个Key", userId, keys.size());
        }
    }

    /**
     * 获取对话列表缓存 Key
     */
    public String getConvListCacheKey(Long userId, int page, int size) {
        return CACHE_CONV_LIST_PREFIX + userId + ":" + page + ":" + size;
    }

    // ==================== 4. 用户在线状态 ====================

    /**
     * 设置用户在线状态
     * 每次请求时刷新，5分钟无活动视为离线
     */
    public void setUserOnline(Long userId) {
        String key = USER_ONLINE_PREFIX + userId;
        redisTemplate.opsForValue().set(key, String.valueOf(System.currentTimeMillis()),
                5, TimeUnit.MINUTES);
    }

    /**
     * 检查用户是否在线
     */
    public boolean isUserOnline(Long userId) {
        String key = USER_ONLINE_PREFIX + userId;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 设置用户离线
     */
    public void setUserOffline(Long userId) {
        String key = USER_ONLINE_PREFIX + userId;
        redisTemplate.delete(key);
    }

    /**
     * 获取在线用户数量
     */
    public long getOnlineUserCount() {
        var keys = redisTemplate.keys(USER_ONLINE_PREFIX + "*");
        return keys != null ? keys.size() : 0;
    }

    // ==================== 5. 统计计数 ====================

    /**
     * 增加统计计数（如总问答次数）
     */
    public long incrementStats(String statName) {
        String key = STATS_PREFIX + statName;
        Long count = redisTemplate.opsForValue().increment(key);
        return count != null ? count : 0;
    }

    /**
     * 获取统计数据
     */
    public long getStats(String statName) {
        String key = STATS_PREFIX + statName;
        String val = redisTemplate.opsForValue().get(key);
        return val != null ? Long.parseLong(val) : 0;
    }
}
