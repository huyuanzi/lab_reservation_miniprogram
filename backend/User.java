package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String password;

    // 角色：0-普通用户，1-实验室管理员，2-超级管理员
    private Integer role;

    // 账号状态：0-禁用，1-正常
    private Integer status;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
