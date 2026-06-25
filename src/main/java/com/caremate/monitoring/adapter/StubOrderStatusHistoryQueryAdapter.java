package com.caremate.monitoring.adapter;

import com.caremate.monitoring.service.OrderStatusHistoryQueryPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 통합 전 컴파일/화면 확인용 stub.
// * 실제 구현 시 2번/4번의 repair_orders, order_status_histories Repository를 사용하는 JPA/MyBatis 어댑터로 교체한다.
 */
@Slf4j
@Component
//@Profile("stub")
public class StubOrderStatusHistoryQueryAdapter implements OrderStatusHistoryQueryPort {

    @Override
    public Optional<OrderStatusSummary> findCustomerOrderStatusSummary(Long orderId, Long memberId) {
        log.warn("StubOrderStatusHistoryQueryAdapter active. Replace with real order adapter. orderId={}, memberId={}", orderId, memberId);
        return Optional.of(new OrderStatusSummary(orderId, memberId, "ACCEPTED"));
    }

    @Override
    public List<OrderStatusHistoryEntry> findHistories(Long orderId) {
        LocalDateTime now = LocalDateTime.now();
        return List.of(
                new OrderStatusHistoryEntry(1L, orderId, "RECEIVED", "RECEIVED", null, "접수 완료", now.minusHours(3)),
                new OrderStatusHistoryEntry(2L, orderId, "RECEIVED", "ACCEPTED", 20L, "예약 확정", now.minusHours(2))
        );
    }
}
