package com.example.lab.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 智能审核规则实体
 * 支持可配置的审核规则
 */
@Data
@Entity
@Table(name = "audit_rule")
public class AuditRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * 规则名称
     */
    @Column(nullable = false)
    private String name;

    /**
     * 规则类型：
     * DURATION - 单次预约时长限制
     * DAILY_COUNT - 单日预约次数限制
     * TIME_RANGE - 预约时间范围限制
     * CONFLICT - 时段冲突检测
     */
    @Column(nullable = false)
    private String ruleType;

    /**
     * 规则描述
     */
    private String description;

    /**
     * 规则配置（JSON格式，存储具体参数）
     * 例如：{"maxHours": 2}、{"maxCount": 3}、{"startTime": "08:00", "endTime": "22:00"}
     */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String ruleConfig;

    /**
     * 是否启用：0-禁用，1-启用
     */
    private Integer status = 1;

    /**
     * 规则优先级（数字越小优先级越高）
     */
    private Integer priority = 0;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    @PrePersist
    protected void onCreate() {
        createTime = LocalDateTime.now();
        updateTime = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updateTime = LocalDateTime.now();
    }
}
