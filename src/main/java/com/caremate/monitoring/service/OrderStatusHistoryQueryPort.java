package com.caremate.monitoring.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Part3 monitoring이 order_status_histories와 repair_orders를 읽기 위한 포트.
 * 실제 구현체는 2번/4번 order Repository가 확정되면 교체한다.
 */
public interface OrderStatusHistoryQueryPort {

    Optional<OrderStatusSummary> findCustomerOrderStatusSummary(Long orderId, Long memberId);

    List<OrderStatusHistoryEntry> findHistories(Long orderId);

    record OrderStatusSummary(Long orderId, Long memberId, String currentStatus) {}

    record OrderStatusHistoryEntry(
            Long id,
            Long repairOrderId,
            String previousStatus,
            String changedStatus,
            Long changedBy,
            String note,
            LocalDateTime changedAt
    ) {}
}
