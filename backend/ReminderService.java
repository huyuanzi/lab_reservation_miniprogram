package com.example.lab.service;

import com.example.lab.entity.Lab;
import com.example.lab.entity.Reminder;
import com.example.lab.entity.Reservation;
import com.example.lab.repository.LabRepository;
import com.example.lab.repository.ReminderRepository;
import com.example.lab.repository.ReservationRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 提醒/通知服务
 */
@Service
public class ReminderService {

    private final ReminderRepository reminderRepository;
    private final ReservationRepository reservationRepository;
    private final LabRepository labRepository;
    private final SmartRecommendService smartRecommendService;

    public ReminderService(ReminderRepository reminderRepository,
                           ReservationRepository reservationRepository,
                           LabRepository labRepository,
                           SmartRecommendService smartRecommendService) {
        this.reminderRepository = reminderRepository;
        this.reservationRepository = reservationRepository;
        this.labRepository = labRepository;
        this.smartRecommendService = smartRecommendService;
    }

    /**
     * 定时任务：每30分钟检查未来1小时内的预约，发送提醒
     */
    @Scheduled(cron = "0 */30 * * * ?")
    public void checkUpcomingReservations() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime oneHourLater = now.plusHours(1);

        // 查询未来1小时内开始的已通过预约
        List<Reservation> upcoming = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == 1) // 已通过
                .filter(r -> r.getStartTime().isAfter(now) && r.getStartTime().isBefore(oneHourLater))
                .toList();

        for (Reservation reservation : upcoming) {
            // 检查是否已发送过提醒
            Reminder existing = reminderRepository.findByReservationIdAndType(reservation.getId(), "reminder");
            if (existing != null) {
                continue; // 已发送过，跳过
            }

            // 创建提醒
            Reminder reminder = new Reminder();
            reminder.setUserId(reservation.getUserId());
            reminder.setReservationId(reservation.getId());
            reminder.setType("reminder");
            reminder.setTitle("预约即将开始");
            
            String startTime = reservation.getStartTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            String endTime = reservation.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm"));
            reminder.setContent(String.format("您的实验室预约将于 %s 开始，结束时间 %s，请按时前往。", startTime, endTime));
            
            reminder.setIsRead(0);
            reminder.setCreateTime(LocalDateTime.now());
            reminderRepository.save(reminder);
        }
    }

    /**
     * 设备故障时通知受影响用户
     */
    public void notifyDeviceFault(Long deviceId, String deviceName, Long labId) {
        // 查询该设备未来未完成的预约（包括待审核和已通过）
        LocalDateTime now = LocalDateTime.now();
        List<Reservation> affectedReservations = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == 0 || r.getStatus() == 1) // 待审核或已通过
                .filter(r -> r.getDeviceIds() != null && r.getDeviceIds().contains(deviceId))
                .filter(r -> r.getEndTime().isAfter(now)) // 未完成
                .toList();

        for (Reservation reservation : affectedReservations) {
            // 创建故障通知
            Reminder reminder = new Reminder();
            reminder.setUserId(reservation.getUserId());
            reminder.setReservationId(reservation.getId());
            reminder.setType("fault");
            reminder.setTitle("设备故障通知");
            
            String startTime = reservation.getStartTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            reminder.setContent(String.format("您预约的设备【%s】出现故障正在维修，原预约时间：%s。已为您推荐替代实验室，请查看。", 
                    deviceName, startTime));
            
            reminder.setIsRead(0);
            reminder.setCreateTime(LocalDateTime.now());
            reminderRepository.save(reminder);

            // TODO: 可以在这里附加推荐替代实验室的信息
        }
    }

    /**
     * 获取用户的通知列表
     */
    public List<Reminder> getUserReminders(Long userId) {
        return reminderRepository.findByUserIdOrderByCreateTimeDesc(userId);
    }

    /**
     * 获取用户未读通知数量
     */
    public long getUnreadCount(Long userId) {
        return reminderRepository.countByUserIdAndIsRead(userId, 0);
    }

    /**
     * 标记通知为已读
     */
    public void markAsRead(Long reminderId) {
        reminderRepository.markAsRead(reminderId);
    }

    /**
     * 标记所有通知为已读
     */
    public void markAllAsRead(Long userId) {
        reminderRepository.markAllAsRead(userId);
    }

    /**
     * 定时任务：每10分钟检查，将已开始但未审核的预约自动拒绝
     */
    @Scheduled(cron = "0 */10 * * * ?")
    public void autoRejectExpiredReservations() {
        LocalDateTime now = LocalDateTime.now();
        
        // 查询已开始但状态仍为待审核的预约
        List<Reservation> expiredReservations = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == 0) // 待审核
                .filter(r -> r.getStartTime().isBefore(now)) // 已开始
                .toList();

        for (Reservation reservation : expiredReservations) {
            // 自动拒绝
            reservation.setStatus(2); // 2-已拒绝
            reservation.setUpdateTime(LocalDateTime.now());
            reservationRepository.save(reservation);
            
            // 发送通知给用户
            Reminder reminder = new Reminder();
            reminder.setUserId(reservation.getUserId());
            reminder.setReservationId(reservation.getId());
            reminder.setType("system");
            reminder.setTitle("预约已自动拒绝");
            
            String startTime = reservation.getStartTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            reminder.setContent(String.format("您预约的实验室（开始时间：%s）因未及时审核，已自动拒绝。请重新提交预约。", startTime));
            
            reminder.setIsRead(0);
            reminder.setCreateTime(LocalDateTime.now());
            reminderRepository.save(reminder);
            
            System.out.println("自动拒绝预约：" + reservation.getId() + "，开始时间：" + startTime);
        }
    }
    
    /**
     * 定时任务：每2分钟检查即将开始的预约
     * 1. 预约开始前15分钟发送提醒
     * 2. 预约开始后25分钟发送最后提醒（即将过期）
     */
    @Scheduled(cron = "0 */2 * * * ?")
    public void checkReservationReminders() {
        LocalDateTime now = LocalDateTime.now();
        
        // 1. 预约即将开始提醒（开始前15分钟）
        // 扩大时间窗口到10分钟，增加容错
        LocalDateTime reminderStartMin = now.plusMinutes(10);
        LocalDateTime reminderStartMax = now.plusMinutes(20);
        
        List<Reservation> startingSoon = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == 1) // 已通过
                .filter(r -> r.getConfirmTime() == null) // 未确认
                .filter(r -> r.getStartTime().isAfter(reminderStartMin) && r.getStartTime().isBefore(reminderStartMax))
                .toList();
        
        for (Reservation reservation : startingSoon) {
            // 检查是否已发送过开始提醒
            List<Reminder> existing = reminderRepository.findByUserIdAndReservationIdAndType(
                    reservation.getUserId(), reservation.getId(), "upcoming");
            if (!existing.isEmpty()) continue;
            
            Lab lab = labRepository.findById(reservation.getLabId()).orElse(null);
            String labName = lab != null ? lab.getName() : "实验室";
            
            Reminder reminder = new Reminder();
            reminder.setUserId(reservation.getUserId());
            reminder.setReservationId(reservation.getId());
            reminder.setType("upcoming");
            reminder.setTitle("预约即将开始");
            long minutesUntilStart = java.time.Duration.between(now, reservation.getStartTime()).toMinutes();
            reminder.setContent(String.format("您预约的【%s】即将在%d分钟后开始（%s），请尽快前往并扫码确认。",
                    labName, minutesUntilStart, reservation.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm"))));
            reminder.setIsRead(0);
            reminder.setCreateTime(now);
            reminderRepository.save(reminder);
            
            System.out.println("发送预约即将开始提醒：" + reservation.getId());
        }
        
        // 2. 预约即将过期提醒（开始后20-30分钟，还有0-10分钟宽限期）
        // 扩大时间窗口，确保不会错过
        LocalDateTime expireSoonMin = now.minusMinutes(30);
        LocalDateTime expireSoonMax = now.minusMinutes(20);
        
        List<Reservation> expiringSoon = reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == 1) // 已通过
                .filter(r -> r.getConfirmTime() == null) // 未确认
                .filter(r -> r.getStartTime().isAfter(expireSoonMin) && r.getStartTime().isBefore(expireSoonMax))
                .toList();
        
        for (Reservation reservation : expiringSoon) {
            // 检查是否已发送过过期提醒
            List<Reminder> existing = reminderRepository.findByUserIdAndReservationIdAndType(
                    reservation.getUserId(), reservation.getId(), "expire_warning");
            if (!existing.isEmpty()) continue;
            
            Lab lab = labRepository.findById(reservation.getLabId()).orElse(null);
            String labName = lab != null ? lab.getName() : "实验室";
            
            // 计算已开始的分钟数和剩余宽限时间
            long minutesSinceStart = java.time.Duration.between(reservation.getStartTime(), now).toMinutes();
            long gracePeriodLeft = 30 - minutesSinceStart;
            if (gracePeriodLeft < 0) gracePeriodLeft = 0;
            
            Reminder reminder = new Reminder();
            reminder.setUserId(reservation.getUserId());
            reminder.setReservationId(reservation.getId());
            reminder.setType("expire_warning");
            reminder.setTitle("预约即将过期");
            reminder.setContent(String.format("您预约的【%s】已开始%d分钟，还有%d分钟宽限期，请尽快扫码确认，否则将被自动取消。",
                    labName, minutesSinceStart, gracePeriodLeft));
            reminder.setIsRead(0);
            reminder.setCreateTime(now);
            reminderRepository.save(reminder);
            
            System.out.println("发送预约即将过期提醒：" + reservation.getId() + "，已开始" + minutesSinceStart + "分钟");
        }
    }
}
