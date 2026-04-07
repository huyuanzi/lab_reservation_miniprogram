package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.Reservation;
import com.example.lab.service.SmartRecommendService;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 智能化功能控制器
 */
@RestController
@RequestMapping("/smart")
public class SmartController {

    private final SmartRecommendService smartRecommendService;

    public SmartController(SmartRecommendService smartRecommendService) {
        this.smartRecommendService = smartRecommendService;
    }

    /**
     * 智能推荐实验室
     * GET /smart/recommend
     * 返回: List<RecommendResult>
     */
    @GetMapping("/recommend")
    public Result<List<SmartRecommendService.RecommendResult>> getRecommendations() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        try {
            List<SmartRecommendService.RecommendResult> recommendations = 
                    smartRecommendService.getRecommendations(userId);
            return Result.success("获取成功", recommendations);
        } catch (Exception e) {
            return Result.error("推荐失败: " + e.getMessage());
        }
    }

    /**
     * 检测用户自身时间冲突
     * POST /smart/check-user-conflict
     * Body: { "startTime": "2024-01-01T09:00:00", "endTime": "2024-01-01T11:00:00" }
     */
    @PostMapping("/check-user-conflict")
    public Result<Map<String, Object>> checkUserConflict(@RequestBody Map<String, String> body) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        String startTimeStr = body.get("startTime");
        String endTimeStr = body.get("endTime");

        if (startTimeStr == null || endTimeStr == null) {
            return Result.error("时间参数不能为空");
        }

        LocalDateTime startTime = LocalDateTime.parse(startTimeStr);
        LocalDateTime endTime = LocalDateTime.parse(endTimeStr);

        List<Reservation> conflicts = smartRecommendService.checkUserConflict(userId, startTime, endTime);
        
        Map<String, Object> result = Map.of(
                "hasConflict", !conflicts.isEmpty(),
                "conflicts", conflicts
        );
        return Result.success(result);
    }

    /**
     * 检测设备占用冲突
     * POST /smart/check-device-conflict
     * Body: { "deviceId": 1, "startTime": "2024-01-01T09:00:00", "endTime": "2024-01-01T11:00:00" }
     */
    @PostMapping("/check-device-conflict")
    public Result<Map<String, Object>> checkDeviceConflict(@RequestBody Map<String, Object> body) {
        Long deviceId = body.get("deviceId") != null ? Long.valueOf(body.get("deviceId").toString()) : null;
        String startTimeStr = (String) body.get("startTime");
        String endTimeStr = (String) body.get("endTime");

        if (deviceId == null || startTimeStr == null || endTimeStr == null) {
            return Result.error("参数不能为空");
        }

        LocalDateTime startTime = LocalDateTime.parse(startTimeStr);
        LocalDateTime endTime = LocalDateTime.parse(endTimeStr);

        boolean isOccupied = smartRecommendService.checkDeviceConflict(deviceId, startTime, endTime);
        
        Map<String, Object> result = Map.of(
                "isOccupied", isOccupied
        );
        return Result.success(result);
    }
}
