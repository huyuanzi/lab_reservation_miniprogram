package com.example.lab.service;

import com.example.lab.entity.AuditRule;
import com.example.lab.entity.Reservation;
import com.example.lab.repository.AuditRuleRepository;
import com.example.lab.repository.ReservationRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 智能审核服务
 * 实现可配置的规则引擎，自动审核预约申请
 */
@Service
public class SmartAuditService {

    private final AuditRuleRepository auditRuleRepository;
    private final ReservationRepository reservationRepository;
    private final ObjectMapper objectMapper;

    public SmartAuditService(AuditRuleRepository auditRuleRepository,
                             ReservationRepository reservationRepository) {
        this.auditRuleRepository = auditRuleRepository;
        this.reservationRepository = reservationRepository;
        this.objectMapper = new ObjectMapper();
        // 初始化默认审核规则
        initDefaultRules();
    }

    /**
     * 审核结果类
     */
    public static class AuditResult {
        private boolean passed;      // 是否通过
        private boolean autoAudit;   // 是否自动审核
        private String reason;       // 未通过原因
        private List<String> violatedRules; // 违反的规则列表

        public AuditResult() {
            this.violatedRules = new ArrayList<>();
        }

        public static AuditResult passed() {
            AuditResult result = new AuditResult();
            result.passed = true;
            result.autoAudit = true;
            return result;
        }

        public static AuditResult rejected(String reason, List<String> violatedRules) {
            AuditResult result = new AuditResult();
            result.passed = false;
            result.autoAudit = true;
            result.reason = reason;
            result.violatedRules = violatedRules;
            return result;
        }

        // Getters and Setters
        public boolean isPassed() { return passed; }
        public void setPassed(boolean passed) { this.passed = passed; }
        public boolean isAutoAudit() { return autoAudit; }
        public void setAutoAudit(boolean autoAudit) { this.autoAudit = autoAudit; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public List<String> getViolatedRules() { return violatedRules; }
        public void setViolatedRules(List<String> violatedRules) { this.violatedRules = violatedRules; }
    }

    /**
     * 执行智能审核
     * @param userId 用户ID
     * @param labId 实验室ID
     * @param startTime 预约开始时间
     * @param endTime 预约结束时间
     * @return 审核结果
     */
    public AuditResult auditReservation(Long userId, Long labId, 
                                        LocalDateTime startTime, LocalDateTime endTime) {
        // 获取所有启用的审核规则
        List<AuditRule> rules = auditRuleRepository.findByStatusOrderByPriorityAsc(1);
        
        List<String> violatedRules = new ArrayList<>();
        
        for (AuditRule rule : rules) {
            boolean rulePassed = checkRule(rule, userId, labId, startTime, endTime);
            if (!rulePassed) {
                violatedRules.add(rule.getName());
            }
        }
        
        // 如果违反了任何规则，返回拒绝结果
        if (!violatedRules.isEmpty()) {
            String reason = "违反以下规则：" + String.join("、", violatedRules);
            return AuditResult.rejected(reason, violatedRules);
        }
        
        // 所有规则通过
        return AuditResult.passed();
    }

    /**
     * 检查单个规则
     */
    private boolean checkRule(AuditRule rule, Long userId, Long labId,
                              LocalDateTime startTime, LocalDateTime endTime) {
        try {
            JsonNode config = objectMapper.readTree(rule.getRuleConfig());
            
            switch (rule.getRuleType()) {
                case "DURATION":
                    return checkDurationRule(config, startTime, endTime);
                case "DAILY_COUNT":
                    return checkDailyCountRule(config, userId, startTime);
                case "TIME_RANGE":
                    return checkTimeRangeRule(config, startTime, endTime);
                case "CONFLICT":
                    return checkConflictRule(labId, startTime, endTime);
                default:
                    return true; // 未知规则类型默认通过
            }
        } catch (Exception e) {
            // 规则解析失败，默认通过（避免阻塞正常预约）
            return true;
        }
    }

    /**
     * 检查预约时长规则
     * 例如：{"maxHours": 2}
     * 使用分钟计算，更精确
     */
    private boolean checkDurationRule(JsonNode config, 
                                      LocalDateTime startTime, LocalDateTime endTime) {
        if (!config.has("maxHours")) return true;
        
        int maxHours = config.get("maxHours").asInt();
        long maxMinutes = maxHours * 60L;
        long actualMinutes = Duration.between(startTime, endTime).toMinutes();
        
        return actualMinutes <= maxMinutes;
    }

    /**
     * 检查单日预约次数规则
     * 例如：{"maxCount": 3}
     */
    private boolean checkDailyCountRule(JsonNode config, Long userId, LocalDateTime startTime) {
        if (!config.has("maxCount")) return true;
        
        int maxCount = config.get("maxCount").asInt();
        LocalDate date = startTime.toLocalDate();
        
        // 查询用户当天的预约次数（包括待审核和已通过）
        long count = reservationRepository.findByUserIdOrderByStartTimeDesc(userId).stream()
                .filter(r -> r.getStatus() == 0 || r.getStatus() == 1)
                .filter(r -> r.getStartTime().toLocalDate().equals(date))
                .count();
        
        return count < maxCount;
    }

    /**
     * 检查预约时间范围规则
     * 例如：{"startTime": "08:00", "endTime": "22:00"}
     */
    private boolean checkTimeRangeRule(JsonNode config, 
                                       LocalDateTime startTime, LocalDateTime endTime) {
        if (!config.has("startTime") || !config.has("endTime")) return true;
        
        String allowedStart = config.get("startTime").asText();
        String allowedEnd = config.get("endTime").asText();
        
        LocalTime start = LocalTime.parse(allowedStart, DateTimeFormatter.ofPattern("HH:mm"));
        LocalTime end = LocalTime.parse(allowedEnd, DateTimeFormatter.ofPattern("HH:mm"));
        
        LocalTime reservationStart = startTime.toLocalTime();
        LocalTime reservationEnd = endTime.toLocalTime();
        
        // 预约时间必须在允许范围内
        return !reservationStart.isBefore(start) && !reservationEnd.isAfter(end);
    }

    /**
     * 检查时段冲突规则
     */
    private boolean checkConflictRule(Long labId, LocalDateTime startTime, LocalDateTime endTime) {
        // 查询该实验室在指定时间段内是否有冲突的预约
        List<Reservation> conflicts = reservationRepository.findByLabIdOrderByStartTimeDesc(labId).stream()
                .filter(r -> r.getStatus() == 0 || r.getStatus() == 1) // 待审核或已通过
                .filter(r -> r.getStartTime().isBefore(endTime) && r.getEndTime().isAfter(startTime))
                .toList();
        
        return conflicts.isEmpty();
    }

    /**
     * 初始化默认审核规则（系统启动时调用）
     */
    public void initDefaultRules() {
        // 检查是否已有规则
        if (auditRuleRepository.count() > 0) {
            return;
        }
        
        // 规则1：单次预约时长不超过2小时
        AuditRule rule1 = new AuditRule();
        rule1.setName("单次预约时长限制");
        rule1.setRuleType("DURATION");
        rule1.setDescription("学生单次预约时长不超过2小时");
        rule1.setRuleConfig("{\"maxHours\": 2}");
        rule1.setPriority(1);
        rule1.setStatus(1);
        auditRuleRepository.save(rule1);
        
        // 规则2：单日预约次数不超过3次
        AuditRule rule2 = new AuditRule();
        rule2.setName("单日预约次数限制");
        rule2.setRuleType("DAILY_COUNT");
        rule2.setDescription("同一学生单日预约次数不超过3次");
        rule2.setRuleConfig("{\"maxCount\": 3}");
        rule2.setPriority(2);
        rule2.setStatus(1);
        auditRuleRepository.save(rule2);
        
        // 规则3：预约时间必须在工作时间内
        AuditRule rule3 = new AuditRule();
        rule3.setName("预约时间范围限制");
        rule3.setRuleType("TIME_RANGE");
        rule3.setDescription("预约时间必须在工作时间内（8:00-22:00）");
        rule3.setRuleConfig("{\"startTime\": \"08:00\", \"endTime\": \"22:00\"}");
        rule3.setPriority(3);
        rule3.setStatus(1);
        auditRuleRepository.save(rule3);
        
        // 规则4：禁止预约已被占用的时段
        AuditRule rule4 = new AuditRule();
        rule4.setName("时段冲突检测");
        rule4.setRuleType("CONFLICT");
        rule4.setDescription("禁止预约已被占用的时段");
        rule4.setRuleConfig("{}");
        rule4.setPriority(0); // 最高优先级
        rule4.setStatus(1);
        auditRuleRepository.save(rule4);
    }
}
