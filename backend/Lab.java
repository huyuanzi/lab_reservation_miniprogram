package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "lab")
public class Lab {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String location;

    private Integer capacity;

    private String description;

    /**
     * 实验室状态：1-开放中, 0-已关闭（null时默认为开放）
     */
    private Integer status = 1;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
