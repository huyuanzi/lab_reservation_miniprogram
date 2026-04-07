package com.example.lab.repository;

import com.example.lab.entity.Reminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface ReminderRepository extends JpaRepository<Reminder, Long> {

    /**
     * 获取用户的通知列表（按创建时间倒序）
     */
    List<Reminder> findByUserIdOrderByCreateTimeDesc(Long userId);

    /**
     * 获取用户未读通知数量
     */
    long countByUserIdAndIsRead(Long userId, Integer isRead);

    /**
     * 标记通知为已读
     */
    @Modifying
    @Transactional
    @Query("UPDATE Reminder r SET r.isRead = 1 WHERE r.id = :id")
    void markAsRead(@Param("id") Long id);

    /**
     * 标记用户所有通知为已读
     */
    @Modifying
    @Transactional
    @Query("UPDATE Reminder r SET r.isRead = 1 WHERE r.userId = :userId AND r.isRead = 0")
    void markAllAsRead(@Param("userId") Long userId);

    /**
     * 检查是否已存在某预约的提醒（避免重复）
     */
    Reminder findByReservationIdAndType(Long reservationId, String type);
    
    /**
     * 根据用户ID、预约ID和类型查询提醒列表
     */
    List<Reminder> findByUserIdAndReservationIdAndType(Long userId, Long reservationId, String type);
}
