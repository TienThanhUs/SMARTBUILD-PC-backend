package com.smartbuildpc.backend.modules.payment.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class VnPayTimeoutScheduler {

    private final PaymentService paymentService;

    @Scheduled(fixedDelay = 60_000)
    public void sweepExpiredVnPayOrders() {
        paymentService.cancelExpiredVnPayOrders();
    }
}
