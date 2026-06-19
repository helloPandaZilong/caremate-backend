package com.caremate.order.event;

import com.caremate.order.entity.OrderStatus;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 상태 전이 발생 시 발행되는 이벤트.
 *
 * 협업 인터페이스 합의 포인트 (추천안 v2.4):
 * 4번이 order_status_histories INSERT 직후 이 이벤트를 발행하면,
 * 3번(monitoring/notification 담당)이
 * {@code @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)} 로 구독하여
 * NotificationService.send(memberId, type, orderId, message) 를 호출, 알림을 발송한다.
 *
 * 커밋 전 롤백 시 유령 알림이 발송되지 않도록, 이 이벤트는 반드시 트랜잭션 커밋 이후에만
 * 실제 부수효과(알림 발송)로 이어져야 한다 — 이는 3번 리스너 쪽 책임이다.
 */
@Getter
public class OrderStatusChangedEvent extends ApplicationEvent {

    private final Long orderId;
    private final Long customerId;
    private final OrderStatus previousStatus;
    private final OrderStatus changedStatus;
    private final String note;

    public OrderStatusChangedEvent(Object source, Long orderId, Long customerId,
                                    OrderStatus previousStatus, OrderStatus changedStatus, String note) {
        super(source);
        this.orderId = orderId;
        this.customerId = customerId;
        this.previousStatus = previousStatus;
        this.changedStatus = changedStatus;
        this.note = note;
    }
}
