package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.Reservation;
import com.example.lab.service.ReservationService;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reservation")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /**
     * 创建预约
     * POST /reservation/create
     * Body: { "labId": 1, "deviceIds": [1, 2, 3], "startTime": "2024-01-15T09:00:00", "endTime": "2024-01-15T12:00:00" }
     * deviceIds 可选，为空表示仅预约实验室空间
     */
    @PostMapping("/create")
    public Result<Map<String, Long>> createReservation(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        Long labId = body.get("labId") != null ? Long.valueOf(body.get("labId").toString()) : null;
        String startTimeStr = (String) body.get("startTime");
        String endTimeStr = (String) body.get("endTime");

        // 解析 deviceIds：支持数字列表 [1, 2, 3]
        List<Long> deviceIds = new java.util.ArrayList<>();
        Object rawDeviceIds = body.get("deviceIds");
        if (rawDeviceIds instanceof java.util.List<?> list) {
            for (Object item : list) {
                if (item != null) {
                    deviceIds.add(Long.valueOf(item.toString()));
                }
            }
        }

        if (labId == null) {
            return Result.error("实验室ID不能为空");
        }
        if (startTimeStr == null || endTimeStr == null) {
            return Result.error("预约时间不能为空");
        }

        LocalDateTime startTime = LocalDateTime.parse(startTimeStr);
        LocalDateTime endTime = LocalDateTime.parse(endTimeStr);

        if (startTime.isAfter(endTime) || startTime.isEqual(endTime)) {
            return Result.error("开始时间必须早于结束时间");
        }
        if (startTime.isBefore(LocalDateTime.now())) {
            return Result.error("不能预约过去的时间");
        }

        try {
            Reservation reservation = reservationService.createReservation(userId, labId, deviceIds, startTime, endTime);
            return Result.success("预约创建成功，等待审核", Map.of("reservationId", reservation.getId()));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 我的预约列表
     * GET /reservation/my
     */
    @GetMapping("/my")
    public Result<List<Reservation>> getMyReservations() {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        List<Reservation> reservations = reservationService.getMyReservations(userId);
        return Result.success(reservations);
    }

    /**
     * 取消预约
     * POST /reservation/cancel/{id}
     */
    @PostMapping("/cancel/{id}")
    public Result<Void> cancelReservation(@PathVariable Long id) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        try {
            reservationService.cancelReservation(id, userId);
            return Result.success("取消预约成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取预约详情
     * GET /reservation/detail/{id}
     */
    @GetMapping("/detail/{id}")
    public Result<Reservation> getReservationDetail(@PathVariable Long id) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        Reservation reservation = reservationService.getReservationById(id);
        if (reservation == null) {
            return Result.error("预约不存在");
        }
        // 只能查看自己的预约
        if (!reservation.getUserId().equals(userId)) {
            return Result.error(403, "无权查看此预约");
        }
        return Result.success(reservation);
    }

    /**
     * 审核预约（管理员功能）
     * POST /reservation/audit/{id}
     * Body: { "status": 1 }  // 1-通过，2-拒绝
     */
    @PostMapping("/audit/{id}")
    public Result<Void> auditReservation(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        Long adminId = UserContext.getCurrentUserId();
        if (adminId == null) {
            return Result.error(401, "请先登录");
        }

        Integer status = body.get("status");
        if (status == null || (status != 1 && status != 2)) {
            return Result.error("状态参数错误：1-通过，2-拒绝");
        }

        try {
            reservationService.auditReservation(id, status);
            String msg = status == 1 ? "预约已通过" : "预约已拒绝";
            return Result.success(msg, null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 扫描实验室二维码确认预约
     * POST /reservation/confirm-by-lab
     * Body: { "labId": 1 }
     * 实验室二维码内容格式：LAB_{labId}，如 LAB_1, LAB_2
     */
    @PostMapping("/confirm-by-lab")
    public Result<Reservation> confirmByLabId(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.getCurrentUserId();
        if (userId == null) {
            return Result.error(401, "请先登录");
        }

        Object labIdObj = body.get("labId");
        if (labIdObj == null) {
            return Result.error("实验室ID不能为空");
        }
        Long labId = Long.valueOf(labIdObj.toString());

        try {
            Reservation reservation = reservationService.confirmByLabId(labId, userId);
            return Result.success("签到成功", reservation);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
