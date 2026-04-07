package com.example.lab.controller;

import com.example.lab.common.Result;
import com.example.lab.service.StatisticsService;
import com.example.lab.util.UserContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/statistics")
public class StatisticsController {

    private final StatisticsService statisticsService;

    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    /**
     * 获取概览统计数据
     * GET /statistics/overview
     */
    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverview() {
        return Result.success(statisticsService.getOverviewStats());
    }

    /**
     * 获取实验室使用统计
     * GET /statistics/lab-usage
     */
    @GetMapping("/lab-usage")
    public Result<Map<String, Object>> getLabUsageStats() {
        return Result.success(statisticsService.getLabUsageStats());
    }

    /**
     * 获取预约趋势统计
     * GET /statistics/reservation-trend
     */
    @GetMapping("/reservation-trend")
    public Result<Map<String, Object>> getReservationTrend() {
        return Result.success(statisticsService.getReservationTrend());
    }

    /**
     * 获取设备使用率统计
     * GET /statistics/device-usage
     */
    @GetMapping("/device-usage")
    public Result<Map<String, Object>> getDeviceUsageStats() {
        return Result.success(statisticsService.getDeviceUsageStats());
    }
}
