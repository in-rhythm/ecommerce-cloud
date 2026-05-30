package com.ecommerce.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * JWT 工具类
 *
 * JWT（JSON Web Token）三个作用：
 * 1. 认证：验证用户身份，服务器不存 Session
 * 2. 授权：Token 中携带用户角色信息
 * 3. 信息传递：Token 中可存放非敏感的元数据
 *
 * 安全注意：
 * - SECRET_KEY 必须足够长（至少256位），生产环境放配置文件或环境变量
 * - Payload 中不要放密码等敏感信息（Payload 只是 Base64 编码，不是加密）
 * - 设置合理的过期时间，降低 Token 泄露风险
 *
 * @author ecommerce
 */
@Slf4j
public class JwtUtil {

    /**
     * 签名密钥
     * 生产环境应从配置中心读取，禁止硬编码
     * 长度至少 256 位（32 字节），这里用 64 字符确保满足要求
     */
    private static final String SECRET_KEY = "ecommerce-jwt-secret-key-2024-microservice-project-min-length-256";

    /**
     * Token 过期时间：24 小时
     */
    private static final long EXPIRATION_TIME = 24 * 60 * 60 * 1000L;

    /**
     * 获取签名密钥
     * HMAC-SHA256 算法要求密钥至少 256 位
     */
    private static SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 JWT Token
     *
     * Token 结构：
     * Header.Payload.Signature
     *
     * @param userId   用户ID
     * @param username 用户名
     * @return JWT Token 字符串
     */
    public static String generateToken(Long userId, String username) {
        // 当前时间
        Date now = new Date();
        // 过期时间
        Date expiration = new Date(now.getTime() + EXPIRATION_TIME);

        // Payload（存放自定义数据）
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);

        return Jwts.builder()
                .claims(claims)                    // 自定义数据
                .subject(String.valueOf(userId))   // 主题（一般为用户ID）
                .issuedAt(now)                     // 签发时间
                .expiration(expiration)            // 过期时间
                .signWith(getSigningKey())         // 签名
                .compact();                        // 生成字符串
    }

    /**
     * 解析 Token，获取其中所有数据
     *
     * @param token JWT Token
     * @return Claims 对象（包含 Payload 中的所有数据）
     * @throws ExpiredJwtException Token 已过期
     * @throws SignatureException  签名无效（被篡改）
     * @throws MalformedJwtException Token 格式错误
     */
    public static Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())   // 设置验证密钥
                .build()
                .parseSignedClaims(token)      // 解析并验证
                .getPayload();                 // 获取 Payload
    }

    /**
     * 验证 Token 是否有效
     *
     * @param token JWT Token
     * @return true=有效, false=无效
     */
    public static boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (ExpiredJwtException e) {
            log.warn("Token 已过期: {}", e.getMessage());
        } catch (SignatureException e) {
            log.warn("Token 签名无效: {}", e.getMessage());
        } catch (MalformedJwtException e) {
            log.warn("Token 格式错误: {}", e.getMessage());
        } catch (Exception e) {
            log.warn("Token 验证失败: {}", e.getMessage());
        }
        return false;
    }

    /**
     * 从 Token 中获取用户 ID
     */
    public static Long getUserId(String token) {
        Claims claims = parseToken(token);
        return claims.get("userId", Long.class);
    }

    /**
     * 从 Token 中获取用户名
     */
    public static String getUsername(String token) {
        Claims claims = parseToken(token);
        return claims.get("username", String.class);
    }
}