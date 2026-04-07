package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "device")
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "lab_id")
    private Long labId;

    @Column(nullable = false)
    private String name;

    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
