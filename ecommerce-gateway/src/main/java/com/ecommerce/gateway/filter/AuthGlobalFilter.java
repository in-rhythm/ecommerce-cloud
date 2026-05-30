package com.ecommerce.gateway.filter;

import com.ecommerce.gateway.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 全局认证过滤器
 *
 * 工作流程：
 * 1. 获取请求路径
 * 2. 判断是否在白名单中 → 是 → 直接放行
 * 3. 不在白名单 → 获取 Authorization 请求头
 * 4. 解析并验证 JWT Token
 * 5. 验证通过 → 将用户信息放入请求头 → 放行到下游服务
 * 6. 验证失败 → 返回 401
 *
 * @author ecommerce
 */
@Slf4j
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    /**
     * 白名单路径：不需要认证
     *
     * 注册：新用户不需要登录
     * 登录：还没有 Token
     * hello：测试接口
     */
    private static final List<String> WHITE_LIST = List.of(
            "/api/user/register",
            "/api/user/login",
            "/api/user/hello",
            "/api/product/hello",
            "/api/order/hello",
            "/api/product/list",
            "/api/product/"
    );

    /**
     * Token 前缀
     * Authorization: Bearer <token>
     */
    private static final String TOKEN_PREFIX = "Bearer ";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // 1. 获取请求路径
        String path = exchange.getRequest().getURI().getPath();
        log.debug("网关接收请求: path={}", path);

        // 2. 白名单路径直接放行
        if (isWhiteListed(path)) {
            log.debug("白名单路径，直接放行: {}", path);
            return chain.filter(exchange);
        }

        // 3. 获取 Token
        String authHeader = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (authHeader == null || !authHeader.startsWith(TOKEN_PREFIX)) {
            log.warn("请求未携带 Token: path={}", path);
            return unauthorized(exchange, "未携带认证Token");
        }

        String token = authHeader.substring(TOKEN_PREFIX.length());

        // 4. 验证 Token
        if (!JwtUtil.validateToken(token)) {
            log.warn("Token 验证失败: path={}", path);
            return unauthorized(exchange, "Token无效或已过期，请重新登录");
        }

        // 5. 验证通过，解析用户信息，添加到请求头传递给下游服务
        Claims claims = JwtUtil.parseToken(token);
        Long userId = claims.get("userId", Long.class);
        String username = claims.get("username", String.class);

        log.info("认证通过: userId={}, username={}, path={}", userId, username, path);

        // 将用户信息添加到请求头，下游服务可以直接获取
        ServerWebExchange modifiedExchange = exchange.mutate()
                .request(r -> r.header("X-User-Id", String.valueOf(userId))
                        .header("X-Username", username))
                .build();

        return chain.filter(modifiedExchange);
    }

    /**
     * 判断路径是否在白名单中
     */
    private boolean isWhiteListed(String path) {
        return WHITE_LIST.stream().anyMatch(path::startsWith);
    }

    /**
     * 返回 401 未授权
     */
    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        exchange.getResponse().getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        String body = String.format("{\"code\":401,\"message\":\"%s\",\"timestamp\":%d}",
                message, System.currentTimeMillis());
        return exchange.getResponse()
                .writeWith(Mono.just(exchange.getResponse()
                        .bufferFactory()
                        .wrap(body.getBytes())));
    }

    @Override
    public int getOrder() {
        return -100;  // 优先级最高
    }
}