package com.caremate.order.service;

import com.caremate.order.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

@Component
@RequiredArgsConstructor
public class OrderNoGenerator {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final RepairOrderRepository repairOrderRepository;

    /**
     * CM-YYYYMMDD-XXXX (XXXX = 0001~9999 랜덤, 충돌 시 재시도).
     */
    public String generate() {
        String date = LocalDate.now().format(DATE_FMT);
        for (int i = 0; i < 10; i++) {
            String seq = String.format("%04d", ThreadLocalRandom.current().nextInt(1, 10000));
            String orderNo = "CM-" + date + "-" + seq;
            if (!repairOrderRepository.existsByOrderNo(orderNo)) {
                return orderNo;
            }
        }
        throw new IllegalStateException("failed to generate unique order_no after 10 attempts");
    }
}
