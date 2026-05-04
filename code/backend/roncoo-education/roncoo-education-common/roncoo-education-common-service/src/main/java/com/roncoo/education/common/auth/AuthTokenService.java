package com.roncoo.education.common.auth;

import com.roncoo.education.common.cache.CacheRedis;
import com.roncoo.education.common.core.base.Constants;
import com.roncoo.education.common.core.base.utils.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
public class AuthTokenService {

    public static final int ACCESS_TOKEN_SECONDS = Constants.SESSIONTIME * 60;
    public static final int REFRESH_TOKEN_SECONDS = 7 * 24 * 60 * 60;
    private static final String TOKEN_TYPE = "Bearer";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CacheRedis cacheRedis;

    public AuthTokenPair issue(Long userId) {
        String accessToken = JwtUtil.create(userId, ACCESS_TOKEN_SECONDS * 1000L);
        String refreshToken = randomToken();

        cacheRedis.set(accessToken, userId, ACCESS_TOKEN_SECONDS, TimeUnit.SECONDS);
        cacheRedis.set(Constants.RedisPre.AUTH_REFRESH + sha256(refreshToken), userId, REFRESH_TOKEN_SECONDS, TimeUnit.SECONDS);

        return new AuthTokenPair()
                .setAccessToken(accessToken)
                .setRefreshToken(refreshToken)
                .setTokenType(TOKEN_TYPE)
                .setExpiresIn(ACCESS_TOKEN_SECONDS)
                .setRefreshExpiresIn(REFRESH_TOKEN_SECONDS);
    }

    public AuthTokenPair refresh(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return null;
        }
        String key = Constants.RedisPre.AUTH_REFRESH + sha256(refreshToken);
        String userId = cacheRedis.get(key);
        if (!StringUtils.hasText(userId)) {
            return null;
        }
        cacheRedis.delete(key);
        return issue(Long.valueOf(userId));
    }

    public Long logout(String accessToken, String refreshToken) {
        Long userId = null;
        if (StringUtils.hasText(accessToken)) {
            String accessUserId = cacheRedis.get(accessToken);
            userId = parseUserId(accessUserId);
            cacheRedis.delete(accessToken);
        }
        if (StringUtils.hasText(refreshToken)) {
            String key = Constants.RedisPre.AUTH_REFRESH + sha256(refreshToken);
            String refreshUserId = cacheRedis.get(key);
            if (userId == null) {
                userId = parseUserId(refreshUserId);
            }
            cacheRedis.delete(key);
        }
        return userId;
    }

    private String randomToken() {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    private Long parseUserId(String userId) {
        if (!StringUtils.hasText(userId)) {
            return null;
        }
        return Long.valueOf(userId);
    }
}
