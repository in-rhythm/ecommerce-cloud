package com.ecommerce.common.util;

/**
 * 用户上下文
 *
 * 使用 ThreadLocal 存储当前请求的用户信息
 * 网关解析 JWT 后设置，下游服务任何地方都能获取
 *
 * ThreadLocal 原理：
 * 每个线程有独立的存储空间，互不干扰
 * 请求处理完后必须 remove()，防止内存泄漏
 *
 * @author ecommerce
 */
public class UserContext {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USERNAME = new ThreadLocal<>();

    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }

    public static Long getUserId() {
        return USER_ID.get();
    }

    public static void setUsername(String username) {
        USERNAME.set(username);
    }

    public static String getUsername() {
        return USERNAME.get();
    }

    /**
     * 清除数据（防止内存泄漏）
     * 必须在请求处理完毕后调用
     */
    public static void clear() {
        USER_ID.remove();
        USERNAME.remove();
    }
}