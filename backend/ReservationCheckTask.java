package com.example.lab.task;

import com.example.lab.service.ReservationService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class ReservationCheckTask {

    private final ReservationService reservationService;

    public ReservationCheckTask(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    /**
     * 定时检查过期未确认的预约
     * 每5分钟执行一次
     * 自动取消已生成二维码但超过开始时间未确认的预约
     */
    @Scheduled(fixedRate = 5 * 60 * 1000) // 5分钟
    public void checkExpiredReservations() {
        System.out.println("【定时任务】开始检查过期未确认的预约...");
        reservationService.autoCancelExpiredReservations();
        System.out.println("【定时任务】检查完成");
    }
}
