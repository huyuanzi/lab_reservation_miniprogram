package com.example.lab.service;

import com.example.lab.entity.Lab;
import com.example.lab.entity.Reminder;
import com.example.lab.entity.Reservation;
import com.example.lab.repository.LabRepository;
import com.example.lab.repository.ReminderRepository;
import com.example.lab.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final LabRepository labRepository;
    private final SmartAuditService smartAuditService;
    private final ReminderRepository reminderRepository;

    public ReservationService(ReservationRepository reservationRepository, 
                              LabRepository labRepository,
                              SmartAuditService smartAuditService,
                              ReminderRepository reminderRepository) {
        this.reservationRepository = reservationRepository;
        this.labRepository = labRepository;
        this.smartAuditService = smartAuditService;
        this.reminderRepository = reminderRepository;
    }

    /**
     * 创建预约（支持并发控制）
     * 使用数据库事务 + 行级锁防止并发冲突
     * @param userId 用户ID
     * @param labId 实验室ID
     * @param deviceIds 设备ID列表（可选，可为空）
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 创建的预约
     */
    @Transactional(isolation = Isolation.SERIALIZABLE, rollbackFor = Exception.class)
    public Reservation createReservation(Long userId, Long labId, List<Long> deviceIds,
                                         LocalDateTime startTime, LocalDateTime endTime) {
        // 步骤1: 检查实验室是否存在且处于开放状态
        Optional<Lab> optionalLab = labRepository.findById(labId);
        if (optionalLab.isEmpty()) {
            throw new RuntimeException("实验室不存在");
        }
        Lab lab = optionalLab.get();
        if (lab.getStatus() != null && lab.getStatus() == 0) {
            throw new RuntimeException("该实验室已关闭，无法预约");
        }

        // 步骤2: 【并发控制核心】使用行级锁查询该实验室在指定时间段内的冲突预约
        // SELECT ... FOR UPDATE 会锁定查询到的记录，其他事务必须等待
        List<Reservation> labConflicts = reservationRepository.findConflictingReservationsWithLock(
                labId, startTime, endTime);
        
        // 步骤3: 检查是否有其他用户（或自己）的预约与该时间段重叠
        if (!labConflicts.isEmpty()) {
            // 检查是否是用户自己的预约
            boolean isOwnConflict = labConflicts.stream()
                    .anyMatch(r -> r.getUserId().equals(userId));
            if (isOwnConflict) {
                throw new RuntimeException("您在该时间段内已有其他预约，无法重复预约");
            } else {
                throw new RuntimeException("该实验室在该时间段内已被其他用户预约，请选择其他时间段");
            }
        }

        // 步骤4: 检查设备时间冲突（仅当选择了设备时）
        if (deviceIds != null && !deviceIds.isEmpty()) {
            List<Reservation> deviceConflicts = reservationRepository.findConflictingReservations(
                    deviceIds, startTime, endTime);
            if (!deviceConflicts.isEmpty()) {
                throw new RuntimeException("所选设备在该时间段内已被预约");
            }
        }

        // 步骤5: 【智能审核】执行自动审核
        SmartAuditService.AuditResult auditResult = smartAuditService.auditReservation(
                userId, labId, startTime, endTime);
        
        // 步骤6: 创建预约记录
        Reservation reservation = new Reservation();
        reservation.setUserId(userId);
        reservation.setLabId(labId);
        reservation.setDeviceIds(deviceIds != null ? deviceIds : Collections.emptyList());
        reservation.setStartTime(startTime);
        reservation.setEndTime(endTime);
        
        // 根据审核结果设置状态
        if (auditResult.isPassed()) {
            // 自动通过
            reservation.setStatus(1); // 1-已通过
        } else {
            // 违反规则，标记为异常（需要人工审核）
            reservation.setStatus(4); // 4-异常（待人工审核）
            reservation.setRemark(auditResult.getReason()); // 记录驳回原因
        }
        
        reservation.setCreateTime(LocalDateTime.now());
        reservation.setUpdateTime(LocalDateTime.now());

        // 步骤7: 保存预约（事务提交时释放锁）
        return reservationRepository.save(reservation);
    }

    /**
     * 通过实验室ID确认预约（用户扫描实验室固定二维码）
     * @param labId 实验室ID
     * @param userId 当前用户ID
     * @return 确认的预约
     */
    public Reservation confirmByLabId(Long labId, Long userId) {
        LocalDateTime now = LocalDateTime.now();
        
        // 查找用户在该实验室的有效预约
        List<Reservation> validReservations = reservationRepository.findValidReservation(userId, labId, now);
        
        if (validReservations.isEmpty()) {
            throw new RuntimeException("当前没有该实验室的有效预约，请确认预约时间和实验室");
        }
        
        // 取第一条有效预约（通常只会有一条）
        Reservation reservation = validReservations.get(0);
        
        if (reservation.getConfirmTime() != null) {
            throw new RuntimeException("预约已确认，无需重复操作");
        }
        
        reservation.setConfirmTime(now);
        reservationRepository.save(reservation);
        
        return reservation;
    }

    /**
     * 自动取消过期未确认的预约
     * 定时任务调用
     * 宽限期：预约开始后30分钟
     */
    public void autoCancelExpiredReservations() {
        LocalDateTime now = LocalDateTime.now();
        // 30分钟前开始的预约视为过期（给予30分钟宽限期）
        LocalDateTime expiredTime = now.minusMinutes(30);
        List<Reservation> expiredReservations = reservationRepository.findExpiredReservations(expiredTime);

        for (Reservation reservation : expiredReservations) {
            reservation.setStatus(3); // 已取消
            reservation.setRemark("超过预约开始时间30分钟未扫码确认，系统自动取消");
            reservationRepository.save(reservation);
            System.out.println("自动取消预约：" + reservation.getId());
            
            // 发送取消提醒通知
            sendCancellationReminder(reservation);
        }
    }
    
    /**
     * 发送预约取消提醒
     */
    private void sendCancellationReminder(Reservation reservation) {
        try {
            Reminder reminder = new Reminder();
            reminder.setUserId(reservation.getUserId());
            reminder.setTitle("预约已自动取消");
            reminder.setContent(String.format("您预约的实验室（开始时间：%s）因超过开始时间30分钟未扫码确认，已自动取消。",
                    reservation.getStartTime()));
            reminder.setType("system");
            reminder.setReservationId(reservation.getId());
            reminder.setIsRead(0);
            reminder.setCreateTime(LocalDateTime.now());
            reminderRepository.save(reminder);
        } catch (Exception e) {
            System.err.println("发送取消提醒失败：" + e.getMessage());
        }
    }

    /**
     * 获取用户的预约列表
     * @param userId 用户ID
     * @return 预约列表
     */
    public List<Reservation> getMyReservations(Long userId) {
        return reservationRepository.findByUserIdOrderByStartTimeDesc(userId);
    }

    /**
     * 取消预约
     * @param reservationId 预约ID
     * @param userId 当前用户ID（用于权限校验）
     */
    public void cancelReservation(Long reservationId, Long userId) {
        Optional<Reservation> optionalReservation = reservationRepository.findById(reservationId);
        if (optionalReservation.isEmpty()) {
            throw new RuntimeException("预约不存在");
        }
        Reservation reservation = optionalReservation.get();
        if (!reservation.getUserId().equals(userId)) {
            throw new RuntimeException("无权取消此预约");
        }
        if (reservation.getStatus() == 3) {
            throw new RuntimeException("预约已取消，无需重复操作");
        }

        reservation.setStatus(3); // 3-已取消
        reservationRepository.save(reservation);
    }

    /**
     * 根据ID查询预约
     */
    public Reservation getReservationById(Long id) {
        return reservationRepository.findById(id).orElse(null);
    }

    /**
     * 获取实验室的预约列表
     */
    public List<Reservation> getReservationsByLabId(Long labId) {
        return reservationRepository.findByLabIdOrderByStartTimeDesc(labId);
    }

    /**
     * 审核预约（通过/拒绝）
     * @param reservationId 预约ID
     * @param status 1-通过，2-拒绝
     */
    public void auditReservation(Long reservationId, Integer status) {
        if (status != 1 && status != 2) {
            throw new RuntimeException("状态参数错误");
        }
        Optional<Reservation> optionalReservation = reservationRepository.findById(reservationId);
        if (optionalReservation.isEmpty()) {
            throw new RuntimeException("预约不存在");
        }
        Reservation reservation = optionalReservation.get();
        if (reservation.getStatus() != 0) {
            throw new RuntimeException("只能审核待审核状态的预约");
        }

        reservation.setStatus(status);
        reservationRepository.save(reservation);
    }

    /**
     * 审核预约（带备注）
     * @param reservationId 预约ID
     * @param status 1-通过，2-拒绝
     * @param remark 审核备注
     */
    public void auditReservation(Long reservationId, Integer status, String remark) {
        if (status != 1 && status != 2) {
            throw new RuntimeException("状态参数错误");
        }
        Optional<Reservation> optionalReservation = reservationRepository.findById(reservationId);
        if (optionalReservation.isEmpty()) {
            throw new RuntimeException("预约不存在");
        }
        Reservation reservation = optionalReservation.get();
        if (reservation.getStatus() != 0) {
            throw new RuntimeException("只能审核待审核状态的预约");
        }

        reservation.setStatus(status);
        // 可以添加remark字段到Reservation实体中
        reservationRepository.save(reservation);
    }

    /**
     * 获取所有预约（管理员用）
     */
    public List<Reservation> getAllReservations() {
        return reservationRepository.findAll();
    }

    /**
     * 检查预约是否已确认
     * @param reservationId 预约ID
     * @return true-已确认，false-未确认
     */
    public boolean isConfirmed(Long reservationId) {
        Optional<Reservation> optionalReservation = reservationRepository.findById(reservationId);
        if (optionalReservation.isEmpty()) {
            return false;
        }
        return optionalReservation.get().getConfirmTime() != null;
    }

    // ========== 智能审核相关方法 ==========

    /**
     * 获取异常预约列表（状态为4-异常）
     */
    public List<Reservation> getAbnormalReservations() {
        return reservationRepository.findAll().stream()
                .filter(r -> r.getStatus() == 4) // 4-异常（待人工审核）
                .sorted((r1, r2) -> r2.getCreateTime().compareTo(r1.getCreateTime()))
                .collect(Collectors.toList());
    }

    /**
     * 人工审核异常预约
     * @param reservationId 预约ID
     * @param status 1-通过，2-拒绝
     * @param remark 审核备注
     */
    public void manualAuditReservation(Long reservationId, Integer status, String remark) {
        if (status != 1 && status != 2) {
            throw new RuntimeException("状态参数错误");
        }
        Optional<Reservation> optionalReservation = reservationRepository.findById(reservationId);
        if (optionalReservation.isEmpty()) {
            throw new RuntimeException("预约不存在");
        }
        Reservation reservation = optionalReservation.get();
        if (reservation.getStatus() != 4) {
            throw new RuntimeException("只能审核异常状态的预约");
        }

        reservation.setStatus(status);
        if (remark != null && !remark.trim().isEmpty()) {
            reservation.setRemark(remark);
        }
        reservation.setUpdateTime(LocalDateTime.now());
        reservationRepository.save(reservation);
    }
}
