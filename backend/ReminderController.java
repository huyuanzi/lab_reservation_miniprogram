package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.Reminder;
import com.example.lab.service.ReminderService;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 通知/提醒控制器
 */
@RestController
@RequestMapping("/reminder")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    /**
     * 获取我的通知列表
     * GET /reminder/list
     */
    @GetMapping("/list")
    public Result<List<Reminder>> getMyReminders() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }
        return Result.success(reminderService.getUserReminders(userId));
    }

    /**
     * 获取未读通知数量
     * GET /reminder/unread-count
     */
    @GetMapping("/unread-count")
    public Result<Map<String, Long>> getUnreadCount() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }
        long count = reminderService.getUnreadCount(userId);
        return Result.success(Map.of("count", count));
    }

    /**
     * 标记通知为已读
     * POST /reminder/read/{id}
     */
    @PostMapping("/read/{id}")
    public Result<Void> markAsRead(@PathVariable Long id) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }
        reminderService.markAsRead(id);
        return Result.success("操作成功", null);
    }

    /**
     * 标记所有通知为已读
     * POST /reminder/read-all
     */
    @PostMapping("/read-all")
    public Result<Void> markAllAsRead() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }
        reminderService.markAllAsRead(userId);
        return Result.success("操作成功", null);
    }
}
