package com.cstudymate.service.impl;

import com.cstudymate.common.constant.SecurityConstant;
import com.cstudymate.common.enums.ErrorCode;
import com.cstudymate.common.exception.BizException;
import com.cstudymate.common.constant.RedisKeyPrefix;
import com.cstudymate.dto.auth.LoginRequest;
import com.cstudymate.dto.auth.RefreshTokenRequest;
import com.cstudymate.service.AuthService;
import com.cstudymate.service.converter.UserProfileConverter;
import com.cstudymate.vo.auth.LoginResponse;
import com.cstudymate.vo.auth.UserProfileVo;
import com.cstudymate.entity.User;
import com.cstudymate.dao.UserDao;
import com.cstudymate.security.jwt.JwtProperties;
import com.cstudymate.security.jwt.JwtTokenProvider;
import com.cstudymate.security.jwt.JwtUserInfo;
import com.cstudymate.security.jwt.TokenBlacklistService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private static final Integer USER_STATUS_ENABLED = 1;

    private final JwtTokenProvider jwtTokenProvider;
    private final JwtProperties jwtProperties;
    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;
    private final UserProfileConverter userProfileConverter;
    private final StringRedisTemplate stringRedisTemplate;
    private final TokenBlacklistService tokenBlacklistService;

    @Override
    public LoginResponse login(LoginRequest request) {
        User user = userDao.selectByUsername(request.getUsername());
        if (user == null || Boolean.TRUE.equals(user.getDeleted())) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }
        if (!USER_STATUS_ENABLED.equals(user.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.LOGIN_FAILED);
        }

        String accessToken = jwtTokenProvider.createAccessToken(user.getId(), user.getUsername());
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getId(), user.getUsername());
        storeRefreshToken(user.getId(), refreshToken);
        UserProfileVo profile = userProfileConverter.toProfile(user);
        return new LoginResponse(accessToken, refreshToken, SecurityConstant.TOKEN_TYPE,
                jwtProperties.getExpiration(), profile);
    }

    @Override
    public LoginResponse refresh(RefreshTokenRequest request) {
        JwtUserInfo userInfo = jwtTokenProvider.parseToken(request.getRefreshToken());
        if (userInfo == null || !SecurityConstant.REFRESH_TOKEN_TYPE.equals(userInfo.getTokenType())) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        String cachedRefreshTokenHash = stringRedisTemplate.opsForValue()
                .get(RedisKeyPrefix.REFRESH_TOKEN + userInfo.getUserId());
        if (!sha256(request.getRefreshToken()).equals(cachedRefreshTokenHash)) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        User user = requireAvailableUser(userInfo.getUserId());
        String accessToken = jwtTokenProvider.createAccessToken(user.getId(), user.getUsername());
        String refreshToken = jwtTokenProvider.createRefreshToken(user.getId(), user.getUsername());
        storeRefreshToken(user.getId(), refreshToken);
        return new LoginResponse(accessToken, refreshToken, SecurityConstant.TOKEN_TYPE,
                jwtProperties.getExpiration(), userProfileConverter.toProfile(user));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logout(Long userId, String authorization) {
        String token = extractToken(authorization);
        if (StringUtils.hasText(token)) {
            long remainSeconds = jwtTokenProvider.getRemainingSeconds(token);
            tokenBlacklistService.addToBlacklist(token, remainSeconds);
        }
        stringRedisTemplate.delete(RedisKeyPrefix.REFRESH_TOKEN + userId);
    }

    @Override
    public UserProfileVo getCurrentUser(Long userId) {
        User user = requireAvailableUser(userId);
        return userProfileConverter.toProfile(user);
    }

    private void storeRefreshToken(Long userId, String refreshToken) {
        long ttlSeconds = Math.max(jwtProperties.getExpiration() * 2, jwtProperties.getExpiration());
        stringRedisTemplate.opsForValue()
                .set(RedisKeyPrefix.REFRESH_TOKEN + userId, sha256(refreshToken), Duration.ofSeconds(ttlSeconds));
    }

    private User requireAvailableUser(Long userId) {
        User user = userDao.selectById(userId);
        if (user == null || Boolean.TRUE.equals(user.getDeleted())) {
            throw new BizException(ErrorCode.UNAUTHORIZED);
        }
        if (!USER_STATUS_ENABLED.equals(user.getStatus())) {
            throw new BizException(ErrorCode.ACCOUNT_DISABLED);
        }
        return user;
    }

    private String extractToken(String authorization) {
        if (!StringUtils.hasText(authorization) || !authorization.startsWith(SecurityConstant.BEARER_PREFIX)) {
            return null;
        }
        return authorization.substring(SecurityConstant.BEARER_PREFIX.length());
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
