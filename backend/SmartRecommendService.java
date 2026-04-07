package com.example.lab.service;

import com.example.lab.entity.Lab;
import com.example.lab.entity.Reservation;
import com.example.lab.repository.LabRepository;
import com.example.lab.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 智能推荐服务
 * 基于用户历史预约记录、设备使用率、时间段推荐最合适的实验室
 */
@Service
public class SmartRecommendService {

    private final ReservationRepository reservationRepository;
    private final LabRepository labRepository;
    private final ReservationService reservationService;

    public SmartRecommendService(ReservationRepository reservationRepository,
                                  LabRepository labRepository,
                                  ReservationService reservationService) {
        this.reservationRepository = reservationRepository;
        this.labRepository = labRepository;
        this.reservationService = reservationService;
    }

    /**
     * 获取智能推荐结果
     * @param userId 用户ID
     * @return Top3推荐结果
     */
    public List<RecommendResult> getRecommendations(Long userId) {
        // 1. 获取用户历史预约记录
        List<Reservation> userHistory = reservationRepository.findByUserIdOrderByStartTimeDesc(userId);

        // 2. 分析用户偏好
        UserPreference preference = analyzeUserPreference(userHistory);

        // 3. 获取所有实验室
        List<Lab> labs = labRepository.findAll();

        // 4. 计算每个实验室的推荐权重
        List<RecommendResult> results = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Lab lab : labs) {
            int score = 0;
            StringBuilder reason = new StringBuilder();

            // 历史偏好 +30分
            if (preference.favoriteLabIds.contains(lab.getId())) {
                score += 30;
                reason.append("符合您的历史偏好; ");
            }

            // 设备使用率低 +40分
            double deviceUsageRate = calculateDeviceUsageRate(lab.getId(), now);
            if (deviceUsageRate < 0.3) {
                score += 40;
                reason.append("设备空闲率高; ");
            } else if (deviceUsageRate < 0.6) {
                score += 20;
                reason.append("设备较空闲; ");
            }

            // 推荐时间段空闲 +30分
            String recommendedTimeSlot = getRecommendedTimeSlot(preference, now);
            boolean isTimeSlotAvailable = checkTimeSlotAvailable(lab.getId(), recommendedTimeSlot, now);
            if (isTimeSlotAvailable) {
                score += 30;
                reason.append("推荐时段空闲");
            }

            if (score > 0) {
                results.add(new RecommendResult(lab, score, reason.toString().trim(), recommendedTimeSlot));
            }
        }

        // 5. 按权重排序，返回Top3
        return results.stream()
                .sorted(Comparator.comparingInt(RecommendResult::getScore).reversed())
                .limit(3)
                .collect(Collectors.toList());
    }

    /**
     * 分析用户偏好
     */
    private UserPreference analyzeUserPreference(List<Reservation> history) {
        UserPreference preference = new UserPreference();

        if (history.isEmpty()) {
            return preference;
        }

        // 统计最常预约的实验室
        Map<Long, Long> labCount = history.stream()
                .collect(Collectors.groupingBy(Reservation::getLabId, Collectors.counting()));
        preference.favoriteLabIds = labCount.entrySet().stream()
                .sorted(Map.Entry.<Long, Long>comparingByValue().reversed())
                .limit(3)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());

        // 统计最常使用的时间段
        Map<String, Integer> timeSlotCount = new HashMap<>();
        for (Reservation r : history) {
            String slot = getTimeSlot(r.getStartTime());
            timeSlotCount.merge(slot, 1, Integer::sum);
        }
        preference.favoriteTimeSlot = timeSlotCount.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("下午");

        // 计算平均预约时长（小时）
        double avgDuration = history.stream()
                .mapToLong(r -> java.time.Duration.between(r.getStartTime(), r.getEndTime()).toHours())
                .average()
                .orElse(2.0);
        preference.averageDuration = (int) Math.round(avgDuration);

        return preference;
    }

    /**
     * 判断时间段（上午/下午/晚上）
     */
    private String getTimeSlot(LocalDateTime time) {
        int hour = time.getHour();
        if (hour < 12) return "上午";
        if (hour < 18) return "下午";
        return "晚上";
    }

    /**
     * 计算实验室设备使用率
     */
    private double calculateDeviceUsageRate(Long labId, LocalDateTime now) {
        // 获取未来24小时内的预约
        LocalDateTime tomorrow = now.plusDays(1);
        List<Reservation> reservations = reservationRepository.findByLabIdOrderByStartTimeDesc(labId);

        // 过滤出未来24小时内的有效预约
        long activeReservations = reservations.stream()
                .filter(r -> r.getStatus() == 1) // 已通过
                .filter(r -> r.getStartTime().isBefore(tomorrow) && r.getEndTime().isAfter(now))
                .count();

        // 假设平均每个实验室同时最多容纳5个预约
        return Math.min(activeReservations / 5.0, 1.0);
    }

    /**
     * 获取推荐的时间段
     */
    private String getRecommendedTimeSlot(UserPreference preference, LocalDateTime now) {
        // 优先使用用户偏好的时间段
        String preferredSlot = preference.favoriteTimeSlot != null ? preference.favoriteTimeSlot : "下午";

        // 如果偏好时间段已过去，选择下一个时间段
        int currentHour = now.getHour();
        if ("上午".equals(preferredSlot) && currentHour >= 12) {
            return "下午";
        }
        if ("下午".equals(preferredSlot) && currentHour >= 18) {
            return "晚上";
        }

        return preferredSlot;
    }

    /**
     * 检查时间段是否空闲
     */
    private boolean checkTimeSlotAvailable(Long labId, String timeSlot, LocalDateTime now) {
        LocalDateTime checkDate = now.plusDays(1); // 检查明天的该时间段
        LocalDateTime startTime, endTime;

        switch (timeSlot) {
            case "上午":
                startTime = checkDate.with(LocalTime.of(8, 0));
                endTime = checkDate.with(LocalTime.of(12, 0));
                break;
            case "晚上":
                startTime = checkDate.with(LocalTime.of(18, 0));
                endTime = checkDate.with(LocalTime.of(22, 0));
                break;
            default: // 下午
                startTime = checkDate.with(LocalTime.of(14, 0));
                endTime = checkDate.with(LocalTime.of(18, 0));
        }

        // 检查该时间段是否已有预约
        List<Reservation> reservations = reservationRepository.findByLabIdOrderByStartTimeDesc(labId);
        return reservations.stream()
                .filter(r -> r.getStatus() == 1) // 已通过
                .noneMatch(r -> r.getStartTime().isBefore(endTime) && r.getEndTime().isAfter(startTime));
    }

    /**
     * 检查用户自身时间冲突
     * @param userId 用户ID
     * @param startTime 新预约开始时间
     * @param endTime 新预约结束时间
     * @return 冲突的预约列表
     */
    public List<Reservation> checkUserConflict(Long userId, LocalDateTime startTime, LocalDateTime endTime) {
        List<Reservation> userHistory = reservationRepository.findByUserIdOrderByStartTimeDesc(userId);
        
        return userHistory.stream()
                .filter(r -> r.getStatus() == 0 || r.getStatus() == 1) // 检查待审核和已通过的预约
                .filter(r -> r.getStartTime().isBefore(endTime) && r.getEndTime().isAfter(startTime))
                .collect(Collectors.toList());
    }

    /**
     * 检查设备占用冲突
     * @param deviceId 设备ID
     * @param startTime 新预约开始时间
     * @param endTime 新预约结束时间
     * @return 是否被占用
     */
    public boolean checkDeviceConflict(Long deviceId, LocalDateTime startTime, LocalDateTime endTime) {
        // 获取所有预约
        List<Reservation> allReservations = reservationRepository.findAll();
        
        return allReservations.stream()
                .filter(r -> r.getStatus() == 0 || r.getStatus() == 1) // 检查待审核和已通过的预约
                .filter(r -> r.getDeviceIds() != null && r.getDeviceIds().contains(deviceId))
                .anyMatch(r -> r.getStartTime().isBefore(endTime) && r.getEndTime().isAfter(startTime));
    }

    /**
     * 用户偏好类
     */
    private static class UserPreference {
        Set<Long> favoriteLabIds = new HashSet<>();
        String favoriteTimeSlot = "下午";
        int averageDuration = 2;
    }

    /**
     * 推荐结果类
     */
    public static class RecommendResult {
        private Lab lab;
        private int score;
        private String reason;
        private String recommendedTimeSlot;

        public RecommendResult(Lab lab, int score, String reason, String recommendedTimeSlot) {
            this.lab = lab;
            this.score = score;
            this.reason = reason;
            this.recommendedTimeSlot = recommendedTimeSlot;
        }

        public Lab getLab() { return lab; }
        public void setLab(Lab lab) { this.lab = lab; }
        public int getScore() { return score; }
        public void setScore(int score) { this.score = score; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getRecommendedTimeSlot() { return recommendedTimeSlot; }
        public void setRecommendedTimeSlot(String recommendedTimeSlot) { this.recommendedTimeSlot = recommendedTimeSlot; }
    }
}
