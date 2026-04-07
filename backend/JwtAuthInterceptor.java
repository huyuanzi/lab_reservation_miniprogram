package com.example.lab.interceptor;

import com.example.lab.util.JwtUtil;
import com.example.lab.util.RequireRole;
import com.example.lab.util.SkipAuth;
import com.example.lab.util.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;

/**
 * JWT 认证拦截器
 * 从请求头中获取 Token 并验证
 * 支持 @SkipAuth 跳过认证
 * 支持 @RequireRole 角色校验
 */
@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    public JwtAuthInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        // OPTIONS 请求直接放行
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        // 检查是否有 @SkipAuth 注解
        if (handler instanceof HandlerMethod) {
            HandlerMethod handlerMethod = (HandlerMethod) handler;
            // 检查方法上的注解
            if (handlerMethod.getMethodAnnotation(SkipAuth.class) != null) {
                return true;
            }
            // 检查类上的注解
            if (handlerMethod.getBeanType().getAnnotation(SkipAuth.class) != null) {
                return true;
            }
        }

        // 从请求头获取 Token
        String authHeader = request.getHeader(JwtUtil.HEADER_NAME);
        String token = null;

        if (authHeader != null && authHeader.startsWith(JwtUtil.TOKEN_PREFIX)) {
            token = authHeader;
        } else if (authHeader != null && !authHeader.isEmpty()) {
            // 兼容不带 Bearer 前缀的情况
            token = authHeader;
        }

        // 验证 Token
        if (token == null || !jwtUtil.validateToken(token)) {
            sendUnauthorizedResponse(response, "未登录或 Token 已过期");
            return false;
        }

        // 获取用户信息并存入上下文
        Long userId = jwtUtil.getUserId(token);
        Integer role = jwtUtil.getRole(token);

        if (userId == null) {
            sendUnauthorizedResponse(response, "Token 无效");
            return false;
        }

        // 检查角色权限
        if (handler instanceof HandlerMethod) {
            HandlerMethod handlerMethod = (HandlerMethod) handler;
            RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
            if (requireRole == null) {
                requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
            }
            
            if (requireRole != null && role < requireRole.value()) {
                String[] roleNames = {"普通用户", "实验室管理员", "超级管理员"};
                String requiredRoleName = requireRole.value() < roleNames.length ? roleNames[requireRole.value()] : "管理员";
                sendForbiddenResponse(response, "权限不足，需要" + requiredRoleName + "权限");
                return false;
            }
        }

        UserContext.set(UserContext.of(userId, role));

        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        // 清理上下文，防止内存泄漏
        UserContext.clear();
    }

    /**
     * 发送未认证响应
     */
    private void sendUnauthorizedResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        String json = "{\"code\":401,\"msg\":\"" + message + "\",\"data\":null}";
        response.getWriter().write(json);
    }

    /**
     * 发送权限不足响应
     */
    private void sendForbiddenResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        String json = "{\"code\":403,\"msg\":\"" + message + "\",\"data\":null}";
        response.getWriter().write(json);
    }
}
