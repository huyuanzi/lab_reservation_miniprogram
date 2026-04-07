package com.example.lab.service;

import com.example.lab.entity.Device;
import com.example.lab.entity.Lab;
import com.example.lab.repository.DeviceRepository;
import com.example.lab.repository.LabRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class LabService {

    private final LabRepository labRepository;
    private final DeviceRepository deviceRepository;

    public LabService(LabRepository labRepository, DeviceRepository deviceRepository) {
        this.labRepository = labRepository;
        this.deviceRepository = deviceRepository;
    }

    /**
     * 获取所有实验室列表
     */
    public List<Lab> getLabList() {
        return labRepository.findAll();
    }

    /**
     * 根据ID获取实验室详情
     */
    public Lab getLabById(Long id) {
        Optional<Lab> lab = labRepository.findById(id);
        return lab.orElse(null);
    }

    /**
     * 获取实验室下的设备列表
     */
    public List<Device> getDevicesByLabId(Long labId) {
        return deviceRepository.findByLabId(labId);
    }

    /**
     * 获取所有设备列表
     */
    public List<Device> getAllDevices() {
        return deviceRepository.findAll();
    }

    /**
     * 创建实验室
     */
    public Lab createLab(Lab lab) {
        lab.setCreateTime(LocalDateTime.now());
        lab.setUpdateTime(LocalDateTime.now());
        return labRepository.save(lab);
    }

    /**
     * 创建实验室（简化版）
     */
    public Lab createLab(String name, String location, Integer capacity, String description) {
        Lab lab = new Lab();
        lab.setName(name);
        lab.setLocation(location);
        lab.setCapacity(capacity);
        lab.setDescription(description);
        lab.setCreateTime(LocalDateTime.now());
        lab.setUpdateTime(LocalDateTime.now());
        return labRepository.save(lab);
    }

    /**
     * 更新实验室
     */
    public Lab updateLab(Lab lab) {
        lab.setUpdateTime(LocalDateTime.now());
        return labRepository.save(lab);
    }

    /**
     * 更新实验室（简化版）
     */
    public Lab updateLab(Long id, String name, String location, Integer capacity, String description) {
        Optional<Lab> optionalLab = labRepository.findById(id);
        if (optionalLab.isEmpty()) {
            throw new RuntimeException("实验室不存在");
        }
        Lab lab = optionalLab.get();
        if (name != null) {
            lab.setName(name);
        }
        if (location != null) {
            lab.setLocation(location);
        }
        if (capacity != null) {
            lab.setCapacity(capacity);
        }
        if (description != null) {
            lab.setDescription(description);
        }
        lab.setUpdateTime(LocalDateTime.now());
        return labRepository.save(lab);
    }

    /**
     * 删除实验室（同时删除关联的设备）
     */
    public void deleteLab(Long id) {
        // 先删除该实验室下的所有设备
        List<Device> devices = deviceRepository.findByLabId(id);
        deviceRepository.deleteAll(devices);
        // 再删除实验室
        labRepository.deleteById(id);
    }

    /**
     * 更新实验室状态
     */
    public void updateLabStatus(Long id, Integer status) {
        Optional<Lab> optionalLab = labRepository.findById(id);
        if (optionalLab.isEmpty()) {
            throw new RuntimeException("实验室不存在");
        }
        Lab lab = optionalLab.get();
        lab.setStatus(status);
        lab.setUpdateTime(LocalDateTime.now());
        labRepository.save(lab);
    }

    // ========== 设备管理 ==========

    /**
     * 新增设备
     */
    public Device createDevice(Long labId, String name, Integer status) {
        Optional<Lab> lab = labRepository.findById(labId);
        if (lab.isEmpty()) {
            throw new RuntimeException("实验室不存在");
        }
        Device device = new Device();
        device.setLabId(labId);
        device.setName(name);
        device.setStatus(status != null ? status : 1);
        device.setCreateTime(LocalDateTime.now());
        device.setUpdateTime(LocalDateTime.now());
        return deviceRepository.save(device);
    }

    /**
     * 更新设备
     */
    public Device updateDevice(Long deviceId, String name, Integer status) {
        Optional<Device> optional = deviceRepository.findById(deviceId);
        if (optional.isEmpty()) {
            throw new RuntimeException("设备不存在");
        }
        Device device = optional.get();
        if (name != null && !name.isBlank()) {
            device.setName(name);
        }
        if (status != null) {
            device.setStatus(status);
        }
        device.setUpdateTime(LocalDateTime.now());
        return deviceRepository.save(device);
    }

    /**
     * 删除设备
     */
    public void deleteDevice(Long deviceId) {
        if (!deviceRepository.existsById(deviceId)) {
            throw new RuntimeException("设备不存在");
        }
        deviceRepository.deleteById(deviceId);
    }
}
