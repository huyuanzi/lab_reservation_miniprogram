package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.*;
import com.example.lab.repository.DeviceRepository;
import com.example.lab.service.*;
import com.example.lab.util.UserContext;
import com.example.lab.util.RequireRole;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequireRole(1)  // 管理员接口至少需要实验室管理员权限
public class AdminController {

    private final UserService userService;
    private final LabService labService;
    private final ReservationService reservationService;
    private final FeedbackService feedbackService;
    private final MessageService messageService;
    private final ReminderService reminderService;
    private final DeviceRepository deviceRepository;

    public AdminController(UserService userService, LabService labService,
                          ReservationService reservationService, FeedbackService feedbackService,
                          MessageService messageService, ReminderService reminderService,
                          DeviceRepository deviceRepository) {
        this.userService = userService;
        this.labService = labService;
        this.reservationService = reservationService;
        this.feedbackService = feedbackService;
        this.messageService = messageService;
        this.reminderService = reminderService;
        this.deviceRepository = deviceRepository;
    }

    // ========== 用户管理（仅超级管理员） ==========

    /**
     * 获取所有用户
     * GET /admin/user/list
     */
    @GetMapping("/user/list")
    @RequireRole(2)  // 仅超级管理员
    public Result<List<User>> getAllUsers() {
        return Result.success(userService.getAllUsers());
    }

    /**
     * 禁用/启用用户
     * POST /admin/user/toggle/{userId}
     */
    @PostMapping("/user/toggle/{userId}")
    @RequireRole(2)  // 仅超级管理员
    public Result<Void> toggleUserStatus(@PathVariable Long userId) {
        try {
            userService.toggleUserStatus(userId);
            return Result.success("操作成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 设置用户角色
     * POST /admin/user/role/{userId}
     * Body: { "role": 1 }
     */
    @PostMapping("/user/role/{userId}")
    @RequireRole(2)  // 仅超级管理员
    public Result<Void> setUserRole(@PathVariable Long userId, @RequestBody Map<String, Integer> body) {
        Integer role = body.get("role");
        if (role == null || role < 0 || role > 2) {
            return Result.error("角色值无效（0-普通用户，1-实验室管理员，2-超级管理员）");
        }
        try {
            userService.setUserRole(userId, role);
            return Result.success("设置成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    // ========== 实验室管理 ==========

    /**
     * 添加实验室
     * POST /admin/lab/create
     * Body: { "name": "xxx", "location": "xxx", "capacity": 30, "description": "xxx" }
     */
    @PostMapping("/lab/create")
    public Result<Map<String, Long>> createLab(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String location = (String) body.get("location");
        Integer capacity = body.get("capacity") != null ? Integer.valueOf(body.get("capacity").toString()) : null;
        String description = (String) body.get("description");

        if (name == null || name.isBlank()) {
            return Result.error("实验室名称不能为空");
        }

        Lab lab = labService.createLab(name, location, capacity, description);
        return Result.success("创建成功", Map.of("labId", lab.getId()));
    }

    /**
     * 更新实验室
     * POST /admin/lab/update/{id}
     * Body: { "name": "xxx", "location": "xxx", "capacity": 30, "description": "xxx" }
     */
    @PostMapping("/lab/update/{id}")
    public Result<Void> updateLab(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String location = (String) body.get("location");
        Integer capacity = body.get("capacity") != null ? Integer.valueOf(body.get("capacity").toString()) : null;
        String description = (String) body.get("description");

        try {
            labService.updateLab(id, name, location, capacity, description);
            return Result.success("更新成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除实验室
     * POST /admin/lab/delete/{id}
     */
    @PostMapping("/lab/delete/{id}")
    public Result<Void> deleteLab(@PathVariable Long id) {
        try {
            labService.deleteLab(id);
            return Result.success("删除成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    // ========== 预约审核 ==========

    /**
     * 获取所有预约
     * GET /admin/reservation/list
     */
    @GetMapping("/reservation/list")
    public Result<List<Reservation>> getAllReservations() {
        return Result.success(reservationService.getAllReservations());
    }

    /**
     * 更新实验室状态
     * POST /admin/lab/status/{id}
     * Body: { "status": 1 }
     */
    @PostMapping("/lab/status/{id}")
    public Result<Void> updateLabStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer status = body.get("status") != null ? Integer.valueOf(body.get("status").toString()) : null;
        if (status == null) {
            return Result.error("状态参数不能为空");
        }
        try {
            labService.updateLabStatus(id, status);
            return Result.success("更新成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    // ========== 异常预约管理（智能审核）==========

    /**
     * 获取异常预约列表（需要人工审核）
     * GET /admin/reservation/abnormal
     */
    @GetMapping("/reservation/abnormal")
    public Result<List<Reservation>> getAbnormalReservations() {
        List<Reservation> list = reservationService.getAbnormalReservations();
        return Result.success(list);
    }

    /**
     * 人工审核异常预约
     * POST /admin/reservation/audit/{id}
     */
    @PostMapping("/reservation/audit/{id}")
    public Result<Void> manualAuditReservation(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Integer status = body.get("status") != null ? Integer.valueOf(body.get("status").toString()) : null;
        String remark = (String) body.get("remark");
        
        if (status == null || (status != 1 && status != 2)) {
            return Result.error("审核状态参数错误");
        }
        
        try {
            reservationService.manualAuditReservation(id, status, remark);
            return Result.success("审核完成", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    // ========== 设备管理 ==========

    /**
     * 获取实验室设备列表
     * GET /admin/device/list/{labId}
     */
    @GetMapping("/device/list/{labId}")
    public Result<List<Device>> getDeviceList(@PathVariable Long labId) {
        return Result.success(labService.getDevicesByLabId(labId));
    }

    /**
     * 新增设备
     * POST /admin/device/create
     * Body: { "labId": 1, "name": "设备名", "status": 1 }
     */
    @PostMapping("/device/create")
    public Result<Map<String, Long>> createDevice(@RequestBody Map<String, Object> body) {
        Long labId = body.get("labId") != null ? Long.valueOf(body.get("labId").toString()) : null;
        String name = (String) body.get("name");
        Integer status = body.get("status") != null ? Integer.valueOf(body.get("status").toString()) : 1;
        if (labId == null) return Result.error("实验室ID不能为空");
        if (name == null || name.isBlank()) return Result.error("设备名称不能为空");
        try {
            Device device = labService.createDevice(labId, name, status);
            return Result.success("创建成功", Map.of("deviceId", device.getId()));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新设备
     * POST /admin/device/update/{id}
     * Body: { "name": "xxx", "status": 1 }
     */
    @PostMapping("/device/update/{id}")
    public Result<Void> updateDevice(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        Integer status = body.get("status") != null ? Integer.valueOf(body.get("status").toString()) : null;
        try {
            // 如果设备状态变为维修中（status=0），触发故障通知
            if (status != null && status == 0) {
                // 获取设备信息
                Device device = deviceRepository.findById(id).orElse(null);
                
                if (device != null) {
                    reminderService.notifyDeviceFault(id, device.getName(), device.getLabId());
                }
            }
            
            labService.updateDevice(id, name, status);
            return Result.success("更新成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除设备
     * POST /admin/device/delete/{id}
     */
    @PostMapping("/device/delete/{id}")
    public Result<Void> deleteDevice(@PathVariable Long id) {
        try {
            labService.deleteDevice(id);
            return Result.success("删除成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    // ========== 留言管理 ==========

    /**
     * 获取所有留言
     * GET /admin/message/list
     */
    @GetMapping("/message/list")
    public Result<List<Message>> getAllMessages() {
        return Result.success(messageService.getAllMessages());
    }

    /**
     * 获取未回复留言
     * GET /admin/message/pending
     */
    @GetMapping("/message/pending")
    public Result<List<Message>> getPendingMessages() {
        return Result.success(messageService.getPendingMessages());
    }

    /**
     * 回复留言
     * POST /admin/message/reply/{id}
     * Body: { "reply": "xxx" }
     */
    @PostMapping("/message/reply/{id}")
    public Result<Void> replyMessage(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String reply = body.get("reply");
        if (reply == null || reply.isBlank()) {
            return Result.error("回复内容不能为空");
        }

        try {
            messageService.replyMessage(id, reply);
            return Result.success("回复成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除留言（超级管理员）
     * POST /admin/message/delete/{id}
     */
    @PostMapping("/message/delete/{id}")
    public Result<Void> deleteMessage(@PathVariable Long id) {
        try {
            messageService.deleteMessageByAdmin(id);
            return Result.success("删除成功", null);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
