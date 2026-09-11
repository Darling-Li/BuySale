package com.rice.trade.security;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.rice.trade.config.TokenSessionProperties;
import com.rice.trade.entity.SystemUser;
import com.rice.trade.mapper.SystemUserMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

@Service
public class TokenSessionService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;
    private final TokenSessionProperties properties;
    private final ObjectMapper objectMapper;
    private final SystemUserMapper systemUserMapper;

    public TokenSessionService(
            StringRedisTemplate redisTemplate,
            TokenSessionProperties properties,
            ObjectMapper objectMapper,
            SystemUserMapper systemUserMapper
    ) {
        this.redisTemplate = redisTemplate;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.systemUserMapper = systemUserMapper;
    }

    public String createSession(Authentication authentication, boolean adminDeviceVerified) {
        if (!properties.isEnabled()) {
            throw new IllegalStateException("Redis 登录会话未启用");
        }
        byte[] random = new byte[32];
        SECURE_RANDOM.nextBytes(random);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
        SystemUser user = systemUserMapper.findByUsername(authentication.getName());
        if (user == null || user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new IllegalStateException("登录用户密码凭据无效");
        }
        String credentialsFingerprint = sha256Hex(user.getPasswordHash());
        TokenSession session = new TokenSession(
                authentication.getName(), credentialsFingerprint, adminDeviceVerified
        );
        try {
            redisTemplate.opsForValue().set(
                    tokenKey(token),
                    objectMapper.writeValueAsString(session),
                    ttl()
            );
            return token;
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("登录会话创建失败", ex);
        }
    }

    public TokenSession findSession(String token) {
        if (!properties.isEnabled() || token == null || token.isBlank()) {
            return null;
        }
        String key = tokenKey(token);
        String value = redisTemplate.opsForValue().get(key);
        if (value == null) {
            return null;
        }
        try {
            TokenSession session = objectMapper.readValue(value, TokenSession.class);
            redisTemplate.expire(key, ttl());
            return session;
        } catch (JsonProcessingException ex) {
            redisTemplate.delete(key);
            return null;
        }
    }

    public void deleteSession(String token) {
        if (token != null && !token.isBlank()) {
            redisTemplate.delete(tokenKey(token));
        }
    }

    public boolean credentialsMatch(TokenSession session, UserDetails user) {
        return session.credentialsFingerprint() != null
                && user.getPassword() != null
                && MessageDigest.isEqual(
                session.credentialsFingerprint().getBytes(StandardCharsets.US_ASCII),
                sha256Hex(user.getPassword()).getBytes(StandardCharsets.US_ASCII)
        );
    }

    public String readToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (properties.getCookieName().equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    public void writeSessionCookie(HttpServletResponse response, String token) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(token, null).toString());
    }

    public void clearSessionCookie(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO).toString());
    }

    private ResponseCookie cookie(String value, Duration maxAge) {
        ResponseCookie.ResponseCookieBuilder builder = ResponseCookie.from(properties.getCookieName(), value)
                .httpOnly(true)
                .secure(properties.isCookieSecure())
                .sameSite(properties.getCookieSameSite())
                .path("/api");
        if (maxAge != null) {
            builder.maxAge(maxAge);
        }
        return builder.build();
    }

    private Duration ttl() {
        return Duration.ofSeconds(Math.max(1L, properties.getTtlSeconds()));
    }

    private String tokenKey(String token) {
        return properties.getKeyPrefix() + sha256Hex(token);
    }

    private String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }
}
