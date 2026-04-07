package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.entity.AuditRule;
import com.example.lab.repository.AuditRuleRepository;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 智能审核规则管理接口
 * 仅管理员可访问
 */
@RestController
@RequestMapping("/admin/audit-rule")
public class AuditRuleController {

    private final AuditRuleRepository auditRuleRepository;

    public AuditRuleController(AuditRuleRepository auditRuleRepository) {
        this.auditRuleRepository = auditRuleRepository;
    }

    /**
     * 获取所有审核规则
     * GET /admin/audit-rule/list
     */
    @GetMapping("/list")
    public Result<List<AuditRule>> list() {
        // 校验管理员权限
        if (UserContext.getCurrentRole() < 1) {
            return Result.error("无权限访问");
        }
        
        List<AuditRule> rules = auditRuleRepository.findAll();
        return Result.success(rules);
    }

    /**
     * 获取启用的审核规则
     * GET /admin/audit-rule/active
     */
    @GetMapping("/active")
    public Result<List<AuditRule>> activeRules() {
        // 校验管理员权限
        if (UserContext.getCurrentRole() < 1) {
            return Result.error("无权限访问");
        }
        
        List<AuditRule> rules = auditRuleRepository.findByStatusOrderByPriorityAsc(1);
        return Result.success(rules);
    }

    /**
     * 新增审核规则
     * POST /admin/audit-rule/create
     */
    @PostMapping("/create")
    public Result<AuditRule> create(@RequestBody Map<String, Object> body) {
        // 校验管理员权限
        if (UserContext.getCurrentRole() < 1) {
            return Result.error("无权限访问");
        }
        
        String name = (String) body.get("name");
        String ruleType = (String) body.get("ruleType");
        String description = (String) body.get("description");
        String ruleConfig = (String) body.get("ruleConfig");
        Integer priority = body.get("priority") != null ? Integer.valueOf(body.get("priority").toString()) : 0;
        
        if (name == null || name.trim().isEmpty()) {
            return Result.error("规则名称不能为空");
        }
        if (ruleType == null || ruleType.trim().isEmpty()) {
            return Result.error("规则类型不能为空");
        }
        if (ruleConfig == null || ruleConfig.trim().isEmpty()) {
            return Result.error("规则配置不能为空");
        }
        
        AuditRule rule = new AuditRule();
        rule.setName(name.trim());
        rule.setRuleType(ruleType.trim());
        rule.setDescription(description);
        rule.setRuleConfig(ruleConfig.trim());
        rule.setPriority(priority);
        rule.setStatus(1);
        
        AuditRule saved = auditRuleRepository.save(rule);
        return Result.success("创建成功", saved);
    }

    /**
     * 更新审核规则
     * POST /admin/audit-rule/update/{id}
     */
    @PostMapping("/update/{id}")
    public Result<AuditRule> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        // 校验管理员权限
        if (UserContext.getCurrentRole() < 1) {
            return Result.error("无权限访问");
        }
        
        Optional<AuditRule> optionalRule = auditRuleRepository.findById(id);
        if (optionalRule.isEmpty()) {
            return Result.error("规则不存在");
        }
        
        AuditRule rule = optionalRule.get();
        
        if (body.get("name") != null) {
            rule.setName(((String) body.get("name")).trim());
        }
        if (body.get("ruleType") != null) {
            rule.setRuleType(((String) body.get("ruleType")).trim());
        }
        if (body.containsKey("description")) {
            rule.setDescription((String) body.get("description"));
        }
        if (body.get("ruleConfig") != null) {
            rule.setRuleConfig(((String) body.get("ruleConfig")).trim());
        }
        if (body.get("priority") != null) {
            rule.setPriority(Integer.valueOf(body.get("priority").toString()));
        }
        if (body.get("status") != null) {
            rule.setStatus(Integer.valueOf(body.get("status").toString()));
        }
        
        AuditRule saved = auditRuleRepository.save(rule);
        return Result.success("更新成功", saved);
    }

    /**
     * 删除审核规则
     * POST /admin/audit-rule/delete/{id}
     */
    @PostMapping("/delete/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        // 校验管理员权限
        if (UserContext.getCurrentRole() < 1) {
            return Result.error("无权限访问");
        }
        
        if (!auditRuleRepository.existsById(id)) {
            return Result.error("规则不存在");
        }
        
        auditRuleRepository.deleteById(id);
        return Result.success("删除成功", null);
    }

    /**
     * 切换规则启用/禁用状态
     * POST /admin/audit-rule/toggle/{id}
     */
    @PostMapping("/toggle/{id}")
    public Result<AuditRule> toggle(@PathVariable Long id) {
        // 校验管理员权限
        if (UserContext.getCurrentRole() < 1) {
            return Result.error("无权限访问");
        }
        
        Optional<AuditRule> optionalRule = auditRuleRepository.findById(id);
        if (optionalRule.isEmpty()) {
            return Result.error("规则不存在");
        }
        
        AuditRule rule = optionalRule.get();
        rule.setStatus(rule.getStatus() == 1 ? 0 : 1);
        AuditRule saved = auditRuleRepository.save(rule);
        
        String msg = saved.getStatus() == 1 ? "已启用" : "已禁用";
        return Result.success(msg, saved);
    }
}
