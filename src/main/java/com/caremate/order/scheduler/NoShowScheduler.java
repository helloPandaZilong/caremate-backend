package com.caremate.order.scheduler;

import com.caremate.order.entity.OrderStatus;
import com.caremate.order.entity.OrderStatusHistory;
import com.caremate.order.entity.RepairOrder;
import com.caremate.order.event.OrderStatusChangedEvent;
import com.caremate.order.repository.OrderStatusHistoryRepository;
import com.caremate.order.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class NoShowScheduler {

    private static final int GRACE_PERIOD_HOURS = 2;
    private static final long FIXED_RATE_MS = 10 * 60 * 1000L;

    private final RepairOrderRepository repairOrderRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Scheduled(fixedRate = FIXED_RATE_MS)
    @Transactional
    public void checkNoShowOrders() {
        LocalDateTime threshold = LocalDateTime.now().minusHours(GRACE_PERIOD_HOURS);

        List<RepairOrder> targets =
                repairOrderRepository.findByStatusAndReservedVisitAtBefore(OrderStatus.ACCEPTED, threshold);

        if (targets.isEmpty()) {
            return;
        }

        log.info("[NoShowScheduler] NO_SHOW 대상 {}건 처리 시작", targets.size());

        for (RepairOrder order : targets) {
            processNoShow(order);
        }

        log.info("[NoShowScheduler] NO_SHOW 처리 완료");
    }

    private void processNoShow(RepairOrder order) {
        String previous = order.getStatus();
        order.changeStatus(OrderStatus.NO_SHOW);
        repairOrderRepository.save(order);

        String note = "예약 시간(" + order.getReservedVisitAt() + ") 경과 후 미방문 자동 처리";

        statusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previous)
                .changedStatus(OrderStatus.NO_SHOW)
                .changedBy(null)
                .note(note)
                .build());

        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                this, order.getId(), order.getMemberId(), previous, OrderStatus.NO_SHOW, note));
    }
}
