package com.example.lab.service;

import com.example.lab.entity.Lab;
import com.example.lab.entity.Reservation;
import com.example.lab.repository.*;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class StatisticsService {

    private final UserRepository userRepository;
    private final LabRepository labRepository;
    private final ReservationRepository reservationRepository;
    private final DeviceRepository deviceRepository;

    public StatisticsService(UserRepository userRepository, LabRepository labRepository,
                            ReservationRepository reservationRepository, DeviceRepository deviceRepository) {
        this.userRepository = userRepository;
        this.labRepository = labRepository;
        this.reservationRepository = reservationRepository;
        this.deviceRepository = deviceRepository;
    }

    /**
     * 获取概览统计数据
     */
    public Map<String, Object> getOverviewStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalUsers = userRepository.count();
        long totalLabs = labRepository.count();
        long totalReservations = reservationRepository.count();
        long totalDevices = deviceRepository.count();

        // 今日预约数
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        LocalDateTime todayEnd = todayStart.plusDays(1);
        // 这里简化处理，实际应该按日期查询

        // 待审核预约数
        List<Reservation> pendingReservations = reservationRepository.findByStatusOrderByStartTimeDesc(0);

        stats.put("totalUsers", totalUsers);
        stats.put("totalLabs", totalLabs);
        stats.put("totalReservations", totalReservations);
        stats.put("totalDevices", totalDevices);
        stats.put("pendingReservations", pendingReservations.size());

        return stats;
    }

    /**
     * 获取实验室使用统计
     */
    public Map<String, Object> getLabUsageStats() {
        Map<String, Object> stats = new HashMap<>();
        List<Map<String, Object>> labStats = new ArrayList<>();

        List<Lab> labs = labRepository.findAll();
        for (Lab lab : labs) {
            Map<String, Object> labStat = new HashMap<>();
            labStat.put("labId", lab.getId());
            labStat.put("labName", lab.getName());

            List<Reservation> reservations = reservationRepository.findByLabIdOrderByStartTimeDesc(lab.getId());
            labStat.put("totalReservations", reservations.size());

            // 计算已完成的预约
            long completedCount = reservations.stream()
                    .filter(r -> r.getStatus() == 1 && r.getConfirmTime() != null)
                    .count();
            labStat.put("completedReservations", completedCount);

            labStats.add(labStat);
        }

        stats.put("labStats", labStats);
        return stats;
    }

    /**
     * 获取预约趋势统计（最近7天）
     */
    public Map<String, Object> getReservationTrend() {
        Map<String, Object> stats = new HashMap<>();
        List<String> dates = new ArrayList<>();
        List<Long> counts = new ArrayList<>();

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM-dd");

        for (int i = 6; i >= 0; i--) {
            LocalDateTime date = LocalDateTime.now().minusDays(i);
            dates.add(date.format(formatter));
            // 这里简化处理，实际应该按日期统计
            counts.add(0L);
        }

        stats.put("dates", dates);
        stats.put("counts", counts);
        return stats;
    }

    /**
     * 获取设备使用率统计
     */
    public Map<String, Object> getDeviceUsageStats() {
        Map<String, Object> stats = new HashMap<>();
        List<Map<String, Object>> deviceStats = new ArrayList<>();

        deviceRepository.findAll().forEach(device -> {
            Map<String, Object> deviceStat = new HashMap<>();
            deviceStat.put("deviceId", device.getId());
            deviceStat.put("deviceName", device.getName());

            // 获取该设备的预约数（通过中间表关联查询）
            List<Reservation> reservations = reservationRepository.findByDeviceId(device.getId());
            deviceStat.put("reservationCount", reservations.size());

            deviceStats.add(deviceStat);
        });

        stats.put("deviceStats", deviceStats);
        return stats;
    }
}
