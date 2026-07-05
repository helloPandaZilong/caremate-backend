package com.caremate.order.scheduler;

import com.caremate.notification.domain.NotificationType;
import com.caremate.notification.event.NoShowWarningEvent;
import com.caremate.notification.repository.NotificationRepository;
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

/**
 * NO_SHOW 자동 판정 스케줄러.
 *
 * ⚠️ 패키지 위치 메모: 13장 공식 패키지 구조상 NoShowScheduler는 `batch` 패키지
 * (MonthlySettlementBatchJob, PolicyExpireScheduler와 함께)로 분류되어 있다.
 * 다만 추천안 v2.4에서는 order 워크플로우와 강하게 결합된 로직이라 4번이 구현하도록
 * 명시했으므로, 우선 order.scheduler에 둔다. 통합 시 6번(batch 담당)과 협의해
 * com.caremate.batch 패키지로 이동시킬지 결정한다(로직 변경 없이 패키지만 이동하면 됨).
 *
 * 규칙(추천안 v2.4 / 18.11):
 * - reserved_visit_at + 2시간이 경과했는데도 IN_REPAIR로 전이되지 않은 ACCEPTED 건을
 *   10분 주기로 점검하여 NO_SHOW로 자동 전이한다.
 * - changedBy = null (시스템 처리)로 order_status_histories에 기록한다.
 * - 전이 후 OrderStatusChangedEvent를 발행해 3번이 NO_SHOW 알림을 발송하도록 한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NoShowScheduler {

    private static final int WARNING_AFTER_RESERVED_HOURS = 1;
    private static final int GRACE_PERIOD_HOURS = 2;
    private static final long FIXED_RATE_MS = 10 * 60 * 1000L; // 10분

    private final RepairOrderRepository repairOrderRepository;
    private final OrderStatusHistoryRepository statusHistoryRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final NotificationRepository notificationRepository;

    @Scheduled(fixedRate = FIXED_RATE_MS)
    @Transactional
    public void checkNoShowOrders() {
        LocalDateTime now = LocalDateTime.now();

        sendNoShowWarnings(now);

        LocalDateTime threshold = now.minusHours(GRACE_PERIOD_HOURS);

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

    private void sendNoShowWarnings(LocalDateTime now) {
        LocalDateTime warningThreshold = now.minusHours(WARNING_AFTER_RESERVED_HOURS);
        LocalDateTime noShowThreshold = now.minusHours(GRACE_PERIOD_HOURS);

        List<RepairOrderRepository.NoShowWarningTarget> targets =
                repairOrderRepository.findNoShowWarningTargets(warningThreshold, noShowThreshold);

        if (targets.isEmpty()) {
            return;
        }

        log.info("[NoShowScheduler] NO_SHOW_WARNING 대상 {}건 확인", targets.size());

        for (RepairOrderRepository.NoShowWarningTarget target : targets) {
            boolean alreadySent = notificationRepository.existsByMemberIdAndRepairOrderIdAndType(
                    target.getShopMemberId(),
                    target.getOrderId(),
                    NotificationType.NO_SHOW_WARNING
            );

            if (alreadySent) {
                continue;
            }

            eventPublisher.publishEvent(new NoShowWarningEvent(
                    target.getShopMemberId(),
                    target.getOrderId(),
                    target.getOrderNo(),
                    target.getReservedVisitAt(),
                    target.getReservedVisitAt().plusHours(GRACE_PERIOD_HOURS)
            ));

            repairOrderRepository.findById(target.getOrderId())
                    .ifPresent(order -> {
                        boolean customerAlreadySent =
                                notificationRepository.existsByMemberIdAndRepairOrderIdAndType(
                                        order.getMemberId(),
                                        target.getOrderId(),
                                        NotificationType.NO_SHOW_WARNING
                                );

                        if (!customerAlreadySent) {
                            eventPublisher.publishEvent(new NoShowWarningEvent(
                                    order.getMemberId(),
                                    target.getOrderId(),
                                    target.getOrderNo(),
                                    target.getReservedVisitAt(),
                                    target.getReservedVisitAt().plusHours(GRACE_PERIOD_HOURS)
                            ));
                        }
                    });

            log.info("[NoShowScheduler] NO_SHOW_WARNING 발행. orderId={}, shopMemberId={}",
                    target.getOrderId(),
                    target.getShopMemberId());
        }
    }


    private void processNoShow(RepairOrder order) {
        OrderStatus previous = order.getStatus();
        order.setStatus(OrderStatus.NO_SHOW);
        repairOrderRepository.save(order);

        String note = "예약 시간(" + order.getReservedVisitAt() + ") 경과 후 미방문 자동 처리";

        statusHistoryRepository.save(OrderStatusHistory.builder()
                .repairOrderId(order.getId())
                .previousStatus(previous)
                .changedStatus(OrderStatus.NO_SHOW)
                .changedBy(null) // 시스템 처리
                .note(note)
                .build());

        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                this, order.getId(), order.getMemberId(), previous, OrderStatus.NO_SHOW, note));
    }
}
