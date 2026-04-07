package com.example.lab.util;

import java.lang.annotation.*;

/**
 * 角色校验注解
 * 标记接口需要的最小角色等级
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequireRole {
    /**
     * 最小角色等级
     * 0 = 普通用户（默认，任何登录用户都能访问）
     * 1 = 实验室管理员
     * 2 = 超级管理员
     */
    int value() default 0;
}
