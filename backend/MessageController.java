package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.Message;
import com.example.lab.service.MessageService;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/message")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * 提交留言
     * POST /message/submit
     * Body: { "labId": 1, "deviceId": 1, "content": "xxx" }
     */
    @PostMapping("/submit")
    public Result<Map<String, Long>> submitMessage(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        Long labId = body.get("labId") != null ? Long.valueOf(body.get("labId").toString()) : null;
        Long deviceId = body.get("deviceId") != null ? Long.valueOf(body.get("deviceId").toString()) : null;
        String content = (String) body.get("content");

        if (content == null || content.isBlank()) {
            return Result.error("留言内容不能为空");
        }

        Message message = messageService.submitMessage(userId, labId, deviceId, content);
        return Result.success("留言提交成功", Map.of("messageId", message.getId()));
    }

    /**
     * 获取我的留言列表
     * GET /message/my
     */
    @GetMapping("/my")
    public Result<List<Message>> getMyMessages() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }
        return Result.success(messageService.getMyMessages(userId));
    }

    /**
     * 获取实验室的留言列表
     * GET /message/lab/{labId}
     */
    @GetMapping("/lab/{labId}")
    public Result<List<Message>> getLabMessages(@PathVariable Long labId) {
        return Result.success(messageService.getLabMessages(labId));
    }

    /**
     * 获取所有公开留言列表（用户端公共留言板）
     * GET /message/public
     */
    @GetMapping("/public")
    public Result<List<Message>> getPublicMessages() {
        return Result.success(messageService.getAllMessages());
    }

    /**
     * 删除留言
     * POST /message/delete/{id}
     */
    @PostMapping("/delete/{id}")
    public Result<Void> deleteMessage(@PathVariable Long id) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        try {
            messageService.deleteMessage(id, userId);
            return Result.success("删除成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
