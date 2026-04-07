package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "announcement")
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;

    private String content;

    // 0-草稿，1-已发布，2-已下线
    private Integer status;

    @Column(name = "create_by")
    private Long createBy;

    @Column(name = "publish_time")
    private LocalDateTime publishTime;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
