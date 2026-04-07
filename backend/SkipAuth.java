package com.example.lab.util;

import java.lang.annotation.*;

/**
 * 跳过认证注解
 * 用于标记不需要登录的接口
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SkipAuth {
}
