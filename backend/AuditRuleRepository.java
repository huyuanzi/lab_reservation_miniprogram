package com.example.lab.repository;

import com.example.lab.entity.AuditRule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditRuleRepository extends JpaRepository<AuditRule, Long> {

    /**
     * 查询所有启用的规则，按优先级排序
     */
    List<AuditRule> findByStatusOrderByPriorityAsc(Integer status);

    /**
     * 根据规则类型查询
     */
    List<AuditRule> findByRuleTypeAndStatus(String ruleType, Integer status);
}
