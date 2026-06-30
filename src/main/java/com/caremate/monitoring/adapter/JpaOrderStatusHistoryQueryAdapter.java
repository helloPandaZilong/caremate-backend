package com.caremate.monitoring.adapter;

import com.caremate.monitoring.service.OrderStatusHistoryQueryPort;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/** 실제 repair_orders / order_status_histories 테이블을 읽는 모니터링 어댑터. */
@Primary
@Component
@RequiredArgsConstructor
public class JpaOrderStatusHistoryQueryAdapter implements OrderStatusHistoryQueryPort {

    private final RepairOrderRepository repairOrderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Override
    public Optional<OrderStatusSummary> findCustomerOrderStatusSummary(Long orderId, Long memberId) {
        return repairOrderRepository.findById(orderId)
                .filter(order -> order.getMemberId().equals(memberId))
                .map(order -> new OrderStatusSummary(
                        order.getId(),
                        order.getMemberId(),
                        order.getStatus().name()
                ));
    }

    @Override
    public List<OrderStatusHistoryEntry> findHistories(Long orderId) {
        return orderStatusHistoryRepository.findByRepairOrderIdOrderByChangedAtAsc(orderId)
                .stream()
                .map(history -> new OrderStatusHistoryEntry(
                        history.getId(),
                        history.getRepairOrderId(),
                        history.getPreviousStatus().name(),
                        history.getChangedStatus().name(),
                        history.getChangedBy(),
                        history.getNote(),
                        history.getChangedAt()
                ))
                .toList();
    }
}
