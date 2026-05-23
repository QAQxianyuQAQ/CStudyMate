package com.cstudymate.security.jwt;

import com.cstudymate.common.constant.RedisKeyPrefix;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final Duration MIN_BLACKLIST_TTL = Duration.ofSeconds(1);

    private final StringRedisTemplate stringRedisTemplate;

    public void addToBlacklist(String token, long remainSeconds) {
        if (!StringUtils.hasText(token) || remainSeconds <= 0) {
            return;
        }
        stringRedisTemplate.opsForValue()
                .set(RedisKeyPrefix.TOKEN_BLACKLIST + sha256(token), "1",
                        remainSeconds <= 0 ? MIN_BLACKLIST_TTL : Duration.ofSeconds(remainSeconds));
    }

    public boolean contains(String token) {
        if (!StringUtils.hasText(token)) {
            return false;
        }
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(RedisKeyPrefix.TOKEN_BLACKLIST + sha256(token)));
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("当前 JDK 不支持 SHA-256", exception);
        }
    }
}
