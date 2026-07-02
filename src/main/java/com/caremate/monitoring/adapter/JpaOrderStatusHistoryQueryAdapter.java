package com.caremate.monitoring.adapter;

import com.caremate.monitoring.service.OrderStatusHistoryQueryPort;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@Profile("!stub")
@RequiredArgsConstructor
public class JpaOrderStatusHistoryQueryAdapter implements OrderStatusHistoryQueryPort {

    private final RepairOrderRepository repairOrderRepository;
    private final OrderStatusHistoryRepository orderStatusHistoryRepository;

    @Override
    public Optional<OrderStatusSummary> findCustomerOrderStatusSummary(Long orderId, Long memberId) {
        return repairOrderRepository.findByIdAndMemberId(orderId, memberId)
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
                        statusName(history.getPreviousStatus()),
                        statusName(history.getChangedStatus()),
                        history.getChangedBy(),
                        history.getNote(),
                        history.getChangedAt()
                ))
                .toList();
    }

    private String statusName(Enum<?> status) {
        return status == null ? null : status.name();
    }

}