package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.Feedback;
import com.example.lab.service.FeedbackService;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    /**
     * 提交评价
     * POST /feedback/submit
     * Body: { "labId": 1, "reservationId": 1, "rating": 5, "content": "实验室环境很好，设备齐全" }
     */
    @PostMapping("/submit")
    public Result<Map<String, Long>> submitFeedback(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        Long labId = body.get("labId") != null ? Long.valueOf(body.get("labId").toString()) : null;
        Long reservationId = body.get("reservationId") != null ? Long.valueOf(body.get("reservationId").toString()) : null;
        Integer rating = body.get("rating") != null ? Integer.valueOf(body.get("rating").toString()) : 5;
        String content = (String) body.get("content");

        if (labId == null) {
            return Result.error("实验室ID不能为空");
        }
        if (content == null || content.isBlank()) {
            return Result.error("评价内容不能为空");
        }
        if (content.length() > 1000) {
            return Result.error("评价内容不能超过1000字");
        }
        if (rating < 1 || rating > 5) {
            return Result.error("评分必须在1-5之间");
        }

        try {
            Feedback feedback = feedbackService.submitFeedback(userId, labId, reservationId, rating, content);
            return Result.success("评价提交成功", Map.of("feedbackId", feedback.getId()));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取实验室的评价列表
     * GET /feedback/lab/{labId}
     */
    @GetMapping("/lab/{labId}")
    public Result<List<Feedback>> getLabFeedbacks(@PathVariable Long labId) {
        List<Feedback> feedbacks = feedbackService.getLabFeedbacks(labId);
        return Result.success(feedbacks);
    }

    /**
     * 我的评价列表
     * GET /feedback/my
     */
    @GetMapping("/my")
    public Result<List<Feedback>> getMyFeedbacks() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        List<Feedback> feedbacks = feedbackService.getMyFeedbacks(userId);
        return Result.success(feedbacks);
    }

    /**
     * 获取评价详情
     * GET /feedback/detail/{id}
     */
    @GetMapping("/detail/{id}")
    public Result<Feedback> getFeedbackDetail(@PathVariable Long id) {
        Feedback feedback = feedbackService.getFeedbackById(id);
        if (feedback == null) {
            return Result.error("评价不存在");
        }
        return Result.success(feedback);
    }

    /**
     * 删除评价
     * POST /feedback/delete/{id}
     */
    @PostMapping("/delete/{id}")
    public Result<Void> deleteFeedback(@PathVariable Long id) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        try {
            feedbackService.deleteFeedback(id, userId);
            return Result.success("删除成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 管理员获取所有评价
     * GET /feedback/admin/all
     */
    @GetMapping("/admin/all")
    public Result<List<Feedback>> getAllFeedbacks() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }
        // TODO: 可以添加管理员权限校验
        List<Feedback> feedbacks = feedbackService.getAllFeedbacks();
        return Result.success(feedbacks);
    }

    /**
     * 检查预约是否已评价
     * GET /feedback/check/{reservationId}
     */
    @GetMapping("/check/{reservationId}")
    public Result<Map<String, Boolean>> checkReviewed(@PathVariable Long reservationId) {
        boolean reviewed = feedbackService.hasReviewed(reservationId);
        return Result.success(Map.of("reviewed", reviewed));
    }
}
