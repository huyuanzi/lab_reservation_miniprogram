package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "feedback")
public class Feedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "lab_id")
    private Long labId;

    @Column(name = "reservation_id")
    private Long reservationId;

    /**
     * 评分（1-5星）
     */
    private Integer rating;

    private String content;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
