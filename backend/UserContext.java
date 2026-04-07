package com.example.lab.util;

import lombok.Data;

/**
 * 用户上下文
 * 使用 ThreadLocal 存储当前请求的用户信息
 */
@Data
public class UserContext {
    private Long userId;
    private Integer role;

    private static final ThreadLocal<UserContext> CONTEXT = new ThreadLocal<>();

    /**
     * 设置当前用户上下文
     */
    public static void set(UserContext context) {
        CONTEXT.set(context);
    }

    /**
     * 获取当前用户上下文
     */
    public static UserContext get() {
        return CONTEXT.get();
    }

    /**
     * 获取当前用户ID
     */
    public static Long getCurrentUserId() {
        UserContext context = CONTEXT.get();
        return context != null ? context.getUserId() : null;
    }

    /**
     * 获取当前用户角色
     */
    public static Integer getCurrentRole() {
        UserContext context = CONTEXT.get();
        return context != null ? context.getRole() : null;
    }

    /**
     * 清除上下文
     */
    public static void clear() {
        CONTEXT.remove();
    }

    /**
     * 创建用户上下文
     */
    public static UserContext of(Long userId, Integer role) {
        UserContext context = new UserContext();
        context.setUserId(userId);
        context.setRole(role);
        return context;
    }
}
