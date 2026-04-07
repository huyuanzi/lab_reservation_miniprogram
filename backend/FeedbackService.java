package com.example.lab.service;

import com.example.lab.entity.Feedback;
import com.example.lab.entity.Reservation;
import com.example.lab.repository.FeedbackRepository;
import com.example.lab.repository.ReservationRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final ReservationRepository reservationRepository;

    public FeedbackService(FeedbackRepository feedbackRepository, ReservationRepository reservationRepository) {
        this.feedbackRepository = feedbackRepository;
        this.reservationRepository = reservationRepository;
    }

    /**
     * 提交评价
     * @param userId 用户ID
     * @param labId 实验室ID
     * @param reservationId 预约ID（可选）
     * @param rating 评分（1-5星）
     * @param content 评价内容
     * @return 创建的评价
     */
    public Feedback submitFeedback(Long userId, Long labId, Long reservationId, Integer rating, String content) {
        // 如果提供了预约ID，验证预约是否存在且属于当前用户
        if (reservationId != null) {
            // 检查是否已评价
            Feedback existingFeedback = feedbackRepository.findByReservationId(reservationId);
            if (existingFeedback != null) {
                throw new RuntimeException("该预约已评价，不能重复评价");
            }
            
            Optional<Reservation> optionalReservation = reservationRepository.findById(reservationId);
            if (optionalReservation.isEmpty()) {
                throw new RuntimeException("预约不存在");
            }
            Reservation reservation = optionalReservation.get();
            if (!reservation.getUserId().equals(userId)) {
                throw new RuntimeException("无权评价此预约");
            }
            if (!reservation.getLabId().equals(labId)) {
                throw new RuntimeException("预约与实验室不匹配");
            }
        }

        Feedback feedback = new Feedback();
        feedback.setUserId(userId);
        feedback.setLabId(labId);
        feedback.setReservationId(reservationId);
        feedback.setRating(rating != null ? rating : 5); // 默认5星
        feedback.setContent(content);
        feedback.setCreateTime(LocalDateTime.now());
        feedback.setUpdateTime(LocalDateTime.now());

        return feedbackRepository.save(feedback);
    }

    /**
     * 提交评价（兼容旧接口）
     */
    public Feedback submitFeedback(Long userId, Long labId, Long reservationId, String content) {
        return submitFeedback(userId, labId, reservationId, 5, content);
    }

    /**
     * 检查预约是否已评价
     */
    public boolean hasReviewed(Long reservationId) {
        if (reservationId == null) return false;
        return feedbackRepository.findByReservationId(reservationId) != null;
    }

    /**
     * 获取所有评价（管理员用）
     */
    public List<Feedback> getAllFeedbacks() {
        return feedbackRepository.findAllByOrderByCreateTimeDesc();
    }

    /**
     * 获取实验室的评价列表
     * @param labId 实验室ID
     * @return 评价列表
     */
    public List<Feedback> getLabFeedbacks(Long labId) {
        return feedbackRepository.findByLabIdOrderByCreateTimeDesc(labId);
    }

    /**
     * 获取用户的评价列表
     * @param userId 用户ID
     * @return 评价列表
     */
    public List<Feedback> getMyFeedbacks(Long userId) {
        return feedbackRepository.findByUserIdOrderByCreateTimeDesc(userId);
    }

    /**
     * 获取评价详情
     * @param id 评价ID
     * @return 评价对象
     */
    public Feedback getFeedbackById(Long id) {
        return feedbackRepository.findById(id).orElse(null);
    }

    /**
     * 删除评价
     * @param id 评价ID
     * @param userId 当前用户ID
     */
    public void deleteFeedback(Long id, Long userId) {
        Optional<Feedback> optionalFeedback = feedbackRepository.findById(id);
        if (optionalFeedback.isEmpty()) {
            throw new RuntimeException("评价不存在");
        }
        Feedback feedback = optionalFeedback.get();
        if (!feedback.getUserId().equals(userId)) {
            throw new RuntimeException("无权删除此评价");
        }
        feedbackRepository.deleteById(id);
    }
}
