package com.example.lab.repository;

import com.example.lab.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FeedbackRepository extends JpaRepository<Feedback, Long> {
    List<Feedback> findByLabIdOrderByCreateTimeDesc(Long labId);
    List<Feedback> findByUserIdOrderByCreateTimeDesc(Long userId);
    
    /**
     * 根据预约ID查找评价（用于判断是否已评价）
     */
    Feedback findByReservationId(Long reservationId);
    
    /**
     * 获取所有评价（管理员用）
     */
    List<Feedback> findAllByOrderByCreateTimeDesc();
}
