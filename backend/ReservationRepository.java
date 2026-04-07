package com.example.lab.repository;

import com.example.lab.entity.Reservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Long> {
    List<Reservation> findByUserIdOrderByStartTimeDesc(Long userId);

    List<Reservation> findByLabIdOrderByStartTimeDesc(Long labId);

    List<Reservation> findByStatusOrderByStartTimeDesc(Integer status);

    /**
     * 检测设备时间冲突：查找在指定时间段内已占用了指定设备列表中任意设备的预约
     */
    @Query("SELECT DISTINCT r FROM Reservation r JOIN r.deviceIds d " +
           "WHERE d IN ?1 AND r.status != 3 " +
           "AND r.startTime < ?3 AND r.endTime > ?2")
    List<Reservation> findConflictingReservations(List<Long> deviceIds,
                                                   LocalDateTime startTime,
                                                   LocalDateTime endTime);

    /**
     * 统计用途：查找包含指定设备的所有预约
     */
    @Query("SELECT r FROM Reservation r JOIN r.deviceIds d WHERE d = ?1 ORDER BY r.startTime DESC")
    List<Reservation> findByDeviceId(Long deviceId);

    Reservation findByQrCode(String qrCode);

    /**
     * 查找已过宽限期未确认的预约（开始后30分钟仍未确认）
     */
    @Query("SELECT r FROM Reservation r WHERE r.status = 1 " +
           "AND r.confirmTime IS NULL AND r.startTime < ?1")
    List<Reservation> findExpiredReservations(LocalDateTime expiredTime);

    /**
     * 查找用户在指定实验室的有效预约（已通过、未确认、当前时间在预约时间范围内）
     */
    @Query("SELECT r FROM Reservation r WHERE r.userId = ?1 AND r.labId = ?2 " +
           "AND r.status = 1 AND r.confirmTime IS NULL " +
           "AND r.startTime <= ?3 AND r.endTime >= ?3")
    List<Reservation> findValidReservation(Long userId, Long labId, LocalDateTime now);

    /**
     * 【并发控制】使用行级锁查询实验室在指定时间段内的冲突预约
     * 使用 SELECT ... FOR UPDATE 锁定相关记录，防止并发冲突
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Reservation r WHERE r.labId = ?1 " +
           "AND r.status IN (0, 1) " +  // 待审核或已通过的预约
           "AND r.startTime < ?3 AND r.endTime > ?2")
    List<Reservation> findConflictingReservationsWithLock(Long labId,
                                                           LocalDateTime startTime,
                                                           LocalDateTime endTime);
}
