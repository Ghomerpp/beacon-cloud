package com.dianshang.service.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 登录 token 存储：优先写 Redis（后端重启不掉登录态，TTL 72 小时），
 * Redis 不可用时自动退回内存 Map 兜底，不影响登录/演示
 */
@Component
public class TokenStore {

    private static final Logger log = LoggerFactory.getLogger(TokenStore.class);
    private static final String KEY_PREFIX = "dianshang:token:";
    private static final Duration TOKEN_TTL = Duration.ofHours(72);

    private final StringRedisTemplate redis;
    private final Map<String, Long> fallback = new ConcurrentHashMap<>();

    public TokenStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public String createToken(Long userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        fallback.put(token, userId);
        try {
            redis.opsForValue().set(KEY_PREFIX + token, String.valueOf(userId), TOKEN_TTL);
        } catch (Exception e) {
            log.warn("Redis 不可用，登录 token 仅保存在内存（重启后需重新登录）: {}", e.getMessage());
        }
        return token;
    }

    public Long getUserId(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        Long cached = fallback.get(token);
        if (cached != null) {
            return cached;
        }
        try {
            String value = redis.opsForValue().get(KEY_PREFIX + token);
            if (value == null) {
                return null;
            }
            Long userId = Long.parseLong(value);
            fallback.put(token, userId);
            return userId;
        } catch (Exception e) {
            return null;
        }
    }

    public void remove(String token) {
        if (token == null) {
            return;
        }
        fallback.remove(token);
        try {
            redis.delete(KEY_PREFIX + token);
        } catch (Exception ignored) {
            // Redis 不可用时内存已删
        }
    }

    public void clear() {
        fallback.clear();
        try {
            Set<String> keys = redis.keys(KEY_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redis.delete(keys);
            }
        } catch (Exception ignored) {
            // Redis 不可用时内存已清
        }
    }
}
