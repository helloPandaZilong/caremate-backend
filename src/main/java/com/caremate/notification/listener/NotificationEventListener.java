package com.caremate.notification.listener;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.event.NoShowWarningEvent;
import com.caremate.notification.event.NotificationEvent;
import com.caremate.notification.service.NotificationService;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.repository.RepairOrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** MD 11.8, 18.7: 상태 변경 트랜잭션 커밋 이후 알림 발송. */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventListener {

    private final NotificationService notificationService;
    private final RepairOrderRepository repairOrderRepository;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handle(NotificationEvent event) {
        if (isStaleEvent(event)) {
            log.info("[NotificationEventListener] 주문 상태가 이미 변경되어 알림 발송 스킵. type={}",
                    event.type());
            return;
        }
        Notification notification = notificationService.create(event);
        notificationService.dispatch(notification);
    }

    /**
     * publish 시점과 리스너 실행 시점 사이에 주문 상태가 바뀌어
     * 더 이상 의미가 없는 이벤트인지 확인한다.
     *
     * - NO_SHOW_WARNING: 스케줄러가 대상 주문을 쿼리한 직후 수리점이 "수리 시작"을 눌러
     *   ACCEPTED → IN_REPAIR로 전이된 경우, 경고 발송은 잘못된 알림이 된다.
     *   AFTER_COMMIT 단계라 별도 트랜잭션에서 최신 커밋 상태를 조회한다.
     */
    private boolean isStaleEvent(NotificationEvent event) {
        if (event instanceof NoShowWarningEvent warning) {
            return repairOrderRepository.findById(warning.repairOrderId())
                    .map(o -> o.getStatus() != OrderStatus.ACCEPTED)
                    .orElse(true); // 주문이 사라졌으면 보수적으로 stale 처리
        }
        return false;
    }
}