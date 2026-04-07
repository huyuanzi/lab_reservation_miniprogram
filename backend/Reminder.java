package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知/提醒实体
 */
@Data
@Entity
@Table(name = "reminder")
public class Reminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 用户ID
     */
    @Column(name = "user_id", nullable = false)
    private Long userId;

    /**
     * 标题
     */
    private String title;

    /**
     * 内容
     */
    @Column(columnDefinition = "TEXT")
    private String content;

    /**
     * 类型：reminder-预约提醒, fault-设备故障
     */
    private String type;

    /**
     * 关联的预约ID
     */
    @Column(name = "reservation_id")
    private Long reservationId;

    /**
     * 是否已读：0-未读, 1-已读
     */
    @Column(name = "is_read")
    private Integer isRead = 0;

    /**
     * 创建时间
     */
    @Column(name = "create_time")
    private LocalDateTime createTime;
}
