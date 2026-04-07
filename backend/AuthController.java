package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.User;
import com.example.lab.service.CaptchaService;
import com.example.lab.service.UserService;
import com.example.lab.util.JwtUtil;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final CaptchaService captchaService;
    private final JwtUtil jwtUtil;

    public AuthController(UserService userService, CaptchaService captchaService, JwtUtil jwtUtil) {
        this.userService = userService;
        this.captchaService = captchaService;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 获取验证码
     * GET /auth/captcha
     * 返回：{ "code": 200, "msg": "success", "data": { "captchaKey": "xxx", "captchaImage": "base64..." } }
     */
    @GetMapping("/captcha")
    public Result<Map<String, String>> getCaptcha() {
        CaptchaService.CaptchaResult captcha = captchaService.generateCaptcha();
        return Result.success(Map.of(
                "captchaKey", captcha.getCaptchaKey(),
                "captchaImage", captcha.getBase64Image()
        ));
    }

    /**
     * 用户注册
     * POST /auth/register
     * Body: { "username": "xxx", "password": "xxx", "captchaKey": "xxx", "captchaCode": "xxx" }
     */
    @PostMapping("/register")
    public Result<Map<String, Long>> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String captchaKey = body.get("captchaKey");
        String captchaCode = body.get("captchaCode");

        // 参数校验
        if (username == null || username.isBlank()) {
            return Result.error("用户名不能为空");
        }
        if (password == null || password.isBlank()) {
            return Result.error("密码不能为空");
        }
        if (captchaKey == null || captchaCode == null) {
            return Result.error("验证码不能为空");
        }

        // 验证码校验
        if (!captchaService.verifyCaptcha(captchaKey, captchaCode)) {
            return Result.error("验证码错误或已过期");
        }

        // 检查用户名是否已存在
        if (userService.isUsernameExists(username)) {
            return Result.error("用户名已存在");
        }

        // 注册用户
        User user = userService.register(username, password);

        return Result.success("注册成功", Map.of("userId", user.getId()));
    }

    /**
     * 用户登录
     * POST /auth/login
     * Body: { "username": "xxx", "password": "xxx", "captchaKey": "xxx", "captchaCode": "xxx" }
     * 返回：{ "userId": xxx, "token": "xxx", "role": x }
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String captchaKey = body.get("captchaKey");
        String captchaCode = body.get("captchaCode");

        // 参数校验
        if (username == null || username.isBlank()) {
            return Result.error("用户名不能为空");
        }
        if (password == null || password.isBlank()) {
            return Result.error("密码不能为空");
        }
        if (captchaKey == null || captchaCode == null) {
            return Result.error("验证码不能为空");
        }

        // 验证码校验
        if (!captchaService.verifyCaptcha(captchaKey, captchaCode)) {
            return Result.error("验证码错误或已过期");
        }

        // 查询用户
        User user = userService.findByUsername(username);
        if (user == null) {
            System.out.println("登录失败：用户不存在，username=" + username);
            return Result.error("用户不存在");
        }

        // 密码校验
        if (!password.equals(user.getPassword())) {
            System.out.println("登录失败：密码错误，username=" + username);
            return Result.error("密码错误");
        }

        // 生成 JWT Token
        String token = jwtUtil.generateToken(user.getId(), user.getRole());

        // 返回用户信息和 Token
        Map<String, Object> data = new HashMap<>();
        data.put("userId", user.getId());
        data.put("token", token);
        data.put("role", user.getRole());

        return Result.success("登录成功", data);
    }

    /**
     * 用户登出
     * POST /auth/logout
     * 注意：JWT 无状态，服务端不需要处理，客户端删除 Token 即可
     */
    @PostMapping("/logout")
    public Result<Void> logout() {
        // JWT 是无状态的，服务端不需要做任何处理
        // 客户端删除本地存储的 Token 即可
        return Result.success("登出成功", null);
    }

    /**
     * 获取当前登录用户ID
     * GET /auth/current
     */
    @GetMapping("/current")
    public Result<Map<String, Long>> getCurrentUser() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "未登录");
        }
        return Result.success(Map.of("userId", userId));
    }

    /**
     * 获取当前登录用户信息
     * GET /auth/profile
     */
    @GetMapping("/profile")
    public Result<User> getUserProfile() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }
        User user = userService.findById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        // 不返回密码
        user.setPassword(null);
        return Result.success(user);
    }

    /**
     * 修改密码
     * POST /auth/change-password
     * Body: { "oldPassword": "xxx", "newPassword": "xxx" }
     */
    @PostMapping("/change-password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        String oldPassword = body.get("oldPassword");
        String newPassword = body.get("newPassword");

        if (oldPassword == null || oldPassword.isBlank()) {
            return Result.error("原密码不能为空");
        }
        if (newPassword == null || newPassword.isBlank()) {
            return Result.error("新密码不能为空");
        }
        if (newPassword.length() < 6) {
            return Result.error("新密码长度不能少于6位");
        }

        try {
            userService.changePassword(userId, oldPassword, newPassword);
            return Result.success("密码修改成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
