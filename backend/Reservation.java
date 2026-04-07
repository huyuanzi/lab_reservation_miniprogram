package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Entity
@Table(name = "reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "lab_id")
    private Long labId;

    /** 关联设备列表，存储在 reservation_device 中间表中 */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reservation_device",
            joinColumns = @JoinColumn(name = "reservation_id"))
    @Column(name = "device_id")
    private List<Long> deviceIds = new ArrayList<>();

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    private Integer status;

    @Column(name = "qr_code")
    private String qrCode;

    @Column(name = "confirm_time")
    private LocalDateTime confirmTime;

    /** 审核备注/驳回原因 */
    private String remark;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
