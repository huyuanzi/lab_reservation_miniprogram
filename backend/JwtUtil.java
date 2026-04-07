package com.example.lab.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类
 * 用于生成和验证 Token
 */
@Component
public class JwtUtil {

    // 密钥（生产环境应从配置文件读取，至少256位）
    @Value("${jwt.secret:ThisIsAVeryLongSecretKeyForJwtTokenGenerationAndValidation2024}")
    private String secret;

    // Token 有效期（7天，单位：毫秒）
    @Value("${jwt.expiration:604800000}")
    private Long expiration;

    // Token 前缀
    public static final String TOKEN_PREFIX = "Bearer ";
    // 请求头名称
    public static final String HEADER_NAME = "Authorization";

    /**
     * 生成密钥
     */
    private SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 Token
     * @param userId 用户ID
     * @param role 用户角色
     * @return JWT Token
     */
    public String generateToken(Long userId, Integer role) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(getSecretKey())
                .compact();
    }

    /**
     * 从 Token 中获取用户ID
     */
    public Long getUserId(String token) {
        Claims claims = parseToken(token);
        if (claims != null) {
            return Long.parseLong(claims.getSubject());
        }
        return null;
    }

    /**
     * 从 Token 中获取用户角色
     */
    public Integer getRole(String token) {
        Claims claims = parseToken(token);
        if (claims != null) {
            Object role = claims.get("role");
            if (role instanceof Integer) {
                return (Integer) role;
            }
            return Integer.valueOf(role.toString());
        }
        return null;
    }

    /**
     * 验证 Token 是否有效
     */
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 解析 Token
     */
    private Claims parseToken(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        // 去除 Bearer 前缀
        if (token.startsWith(TOKEN_PREFIX)) {
            token = token.substring(TOKEN_PREFIX.length());
        }
        return Jwts.parser()
                .verifyWith(getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 判断 Token 是否即将过期（小于1天）
     */
    public boolean isTokenExpiringSoon(String token) {
        try {
            Claims claims = parseToken(token);
            if (claims == null) return true;
            Date expiration = claims.getExpiration();
            // 如果剩余时间小于1天，认为即将过期
            return expiration.getTime() - System.currentTimeMillis() < 86400000;
        } catch (Exception e) {
            return true;
        }
    }
}
