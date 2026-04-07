package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.Device;
import com.example.lab.entity.Lab;
import com.example.lab.service.LabService;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/lab")
public class LabController {

    private final LabService labService;

    public LabController(LabService labService) {
        this.labService = labService;
    }

    /**
     * 获取实验室列表
     * GET /lab/list
     */
    @GetMapping("/list")
    public Result<List<Lab>> getLabList() {
        List<Lab> labs = labService.getLabList();
        return Result.success(labs);
    }

    /**
     * 获取实验室详情
     * GET /lab/detail/{id}
     */
    @GetMapping("/detail/{id}")
    public Result<Lab> getLabDetail(@PathVariable Long id) {
        Lab lab = labService.getLabById(id);
        if (lab == null) {
            return Result.error("实验室不存在");
        }
        return Result.success(lab);
    }

    /**
     * 获取实验室下的设备列表
     * GET /lab/{labId}/devices
     */
    @GetMapping("/{labId}/devices")
    public Result<List<Device>> getLabDevices(@PathVariable Long labId) {
        // 先检查实验室是否存在
        Lab lab = labService.getLabById(labId);
        if (lab == null) {
            return Result.error("实验室不存在");
        }
        List<Device> devices = labService.getDevicesByLabId(labId);
        return Result.success(devices);
    }

    /**
     * 获取所有设备列表（公开接口，用于设备ID到名称的映射）
     * GET /device/list
     */
    @GetMapping("/device/list")
    public Result<List<Device>> getAllDevices() {
        List<Device> devices = labService.getAllDevices();
        return Result.success(devices);
    }

    /**
     * 创建实验室（管理员）
     * POST /lab/create
     */
    @PostMapping("/create")
    public Result<Map<String, Long>> createLab(@RequestBody Lab lab) {
        if (lab.getName() == null || lab.getName().isBlank()) {
            return Result.error("实验室名称不能为空");
        }
        Lab createdLab = labService.createLab(lab);
        return Result.success("创建成功", Map.of("labId", createdLab.getId()));
    }

    /**
     * 更新实验室（管理员）
     * POST /lab/update
     */
    @PostMapping("/update")
    public Result<Void> updateLab(@RequestBody Lab lab) {
        if (lab.getId() == null) {
            return Result.error("实验室ID不能为空");
        }
        Lab existingLab = labService.getLabById(lab.getId());
        if (existingLab == null) {
            return Result.error("实验室不存在");
        }
        labService.updateLab(lab);
        return Result.success("更新成功", null);
    }

    /**
     * 删除实验室（管理员）
     * POST /lab/delete/{id}
     */
    @PostMapping("/delete/{id}")
    public Result<Void> deleteLab(@PathVariable Long id) {
        Lab existingLab = labService.getLabById(id);
        if (existingLab == null) {
            return Result.error("实验室不存在");
        }
        labService.deleteLab(id);
        return Result.success("删除成功", null);
    }
}
