package com.cstudymate.security.jwt;

import com.cstudymate.common.constant.SecurityConstant;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class JwtTokenProvider {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final String JWT_ALGORITHM = "HS256";
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final JwtProperties jwtProperties;
    private final ObjectMapper objectMapper;

    public String createAccessToken(Long userId, String username) {
        return createToken(userId, username, SecurityConstant.ACCESS_TOKEN_TYPE, jwtProperties.getExpiration());
    }

    public String createRefreshToken(Long userId, String username) {
        long refreshExpiration = Math.max(jwtProperties.getExpiration() * 2, jwtProperties.getExpiration());
        return createToken(userId, username, SecurityConstant.REFRESH_TOKEN_TYPE, refreshExpiration);
    }

    public JwtUserInfo parseToken(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        String unsignedToken = parts[0] + "." + parts[1];
        if (!constantTimeEquals(sign(unsignedToken), parts[2])) {
            return null;
        }
        Map<String, Object> payload = decodeJson(parts[1]);
        if (payload == null) {
            return null;
        }
        Long expiresAt = toLong(payload.get(SecurityConstant.TOKEN_CLAIM_EXPIRES_AT));
        if (expiresAt == null || Instant.now().getEpochSecond() >= expiresAt) {
            return null;
        }
        Long userId = toLong(payload.get(SecurityConstant.TOKEN_CLAIM_USER_ID));
        String username = toStringValue(payload.get(SecurityConstant.TOKEN_CLAIM_USERNAME));
        String tokenType = toStringValue(payload.get(SecurityConstant.TOKEN_CLAIM_TYPE));
        if (userId == null || !StringUtils.hasText(username) || !StringUtils.hasText(tokenType)) {
            return null;
        }
        return new JwtUserInfo(userId, username, tokenType, expiresAt);
    }

    public Long parseUserId(String token) {
        JwtUserInfo userInfo = parseToken(token);
        if (userInfo == null || !SecurityConstant.ACCESS_TOKEN_TYPE.equals(userInfo.getTokenType())) {
            return null;
        }
        return userInfo.getUserId();
    }

    public long getRemainingSeconds(String token) {
        JwtUserInfo userInfo = parseToken(token);
        if (userInfo == null || userInfo.getExpiresAt() == null) {
            return 0L;
        }
        return Math.max(userInfo.getExpiresAt() - Instant.now().getEpochSecond(), 0L);
    }

    private String createToken(Long userId, String username, String tokenType, long expirationSeconds) {
        long issuedAt = Instant.now().getEpochSecond();
        Map<String, Object> header = new LinkedHashMap<>();
        header.put("alg", JWT_ALGORITHM);
        header.put("typ", "JWT");

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put(SecurityConstant.TOKEN_CLAIM_USER_ID, userId);
        payload.put(SecurityConstant.TOKEN_CLAIM_USERNAME, username);
        payload.put(SecurityConstant.TOKEN_CLAIM_TYPE, tokenType);
        payload.put(SecurityConstant.TOKEN_CLAIM_ISSUED_AT, issuedAt);
        payload.put(SecurityConstant.TOKEN_CLAIM_EXPIRES_AT, issuedAt + expirationSeconds);
        payload.put(SecurityConstant.TOKEN_CLAIM_NONCE, UUID.randomUUID().toString());

        String unsignedToken = base64UrlEncodeJson(header) + "." + base64UrlEncodeJson(payload);
        return unsignedToken + "." + sign(unsignedToken);
    }

    private String base64UrlEncodeJson(Map<String, Object> data) {
        try {
            byte[] jsonBytes = objectMapper.writeValueAsBytes(data);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(jsonBytes);
        } catch (Exception exception) {
            throw new IllegalStateException("JWT 序列化失败", exception);
        }
    }

    private Map<String, Object> decodeJson(String value) {
        try {
            byte[] bytes = Base64.getUrlDecoder().decode(value);
            return objectMapper.readValue(bytes, MAP_TYPE);
        } catch (Exception exception) {
            return null;
        }
    }

    private String sign(String unsignedToken) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            byte[] secretBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
            mac.init(new SecretKeySpec(secretBytes, HMAC_SHA256));
            byte[] signature = mac.doFinal(unsignedToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception exception) {
            throw new IllegalStateException("JWT 签名失败", exception);
        }
    }

    private boolean constantTimeEquals(String left, String right) {
        if (!StringUtils.hasText(left) || !StringUtils.hasText(right)) {
            return false;
        }
        byte[] leftBytes = left.getBytes(StandardCharsets.UTF_8);
        byte[] rightBytes = right.getBytes(StandardCharsets.UTF_8);
        if (leftBytes.length != rightBytes.length) {
            return false;
        }
        int result = 0;
        for (int index = 0; index < leftBytes.length; index++) {
            result |= leftBytes[index] ^ rightBytes[index];
        }
        return result == 0;
    }

    private Long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && text.matches("\\d+")) {
            return Long.valueOf(text);
        }
        return null;
    }

    private String toStringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
