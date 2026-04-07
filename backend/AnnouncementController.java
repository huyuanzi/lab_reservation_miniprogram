package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.Announcement;
import com.example.lab.service.AnnouncementService;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/announcement")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    /**
     * 获取已发布的公告列表
     * GET /announcement/list
     */
    @GetMapping("/list")
    public Result<List<Announcement>> getPublishedAnnouncements() {
        return Result.success(announcementService.getPublishedAnnouncements());
    }

    /**
     * 获取公告详情
     * GET /announcement/detail/{id}
     */
    @GetMapping("/detail/{id}")
    public Result<Announcement> getAnnouncementDetail(@PathVariable Long id) {
        Announcement announcement = announcementService.getAnnouncementById(id);
        if (announcement == null) {
            return Result.error("公告不存在");
        }
        return Result.success(announcement);
    }

    // ========== 管理员接口 ==========

    /**
     * 创建公告（管理员）
     * POST /announcement/admin/create
     * Body: { "title": "xxx", "content": "xxx" }
     */
    @PostMapping("/admin/create")
    public Result<Map<String, Long>> createAnnouncement(@RequestBody Map<String, String> body) {
        Long adminId = UserContext.getCurrentUserId();
        if (adminId == null) {
            return Result.error(401, "请先登录");
        }

        String title = body.get("title");
        String content = body.get("content");

        if (title == null || title.isBlank()) {
            return Result.error("标题不能为空");
        }
        if (content == null || content.isBlank()) {
            return Result.error("内容不能为空");
        }

        Announcement announcement = announcementService.createAnnouncement(adminId, title, content);
        return Result.success("创建成功", Map.of("announcementId", announcement.getId()));
    }

    /**
     * 更新公告（管理员）
     * POST /announcement/admin/update/{id}
     * Body: { "title": "xxx", "content": "xxx" }
     */
    @PostMapping("/admin/update/{id}")
    public Result<Void> updateAnnouncement(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String title = body.get("title");
        String content = body.get("content");

        try {
            announcementService.updateAnnouncement(id, title, content);
            return Result.success("更新成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除公告（管理员）
     * POST /announcement/admin/delete/{id}
     */
    @PostMapping("/admin/delete/{id}")
    public Result<Void> deleteAnnouncement(@PathVariable Long id) {
        announcementService.deleteAnnouncement(id);
        return Result.success("删除成功", null);
    }

    /**
     * 获取所有公告（管理员）
     * GET /announcement/admin/all
     */
    @GetMapping("/admin/all")
    public Result<List<Announcement>> getAllAnnouncements() {
        return Result.success(announcementService.getAllAnnouncements());
    }
}
