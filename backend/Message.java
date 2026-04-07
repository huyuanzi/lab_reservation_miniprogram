package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "message")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "lab_id")
    private Long labId;

    @Column(name = "device_id")
    private Long deviceId;

    private String content;

    // 0-未回复，1-已回复
    private Integer status;

    private String reply;

    @Column(name = "reply_time")
    private LocalDateTime replyTime;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
