package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/** PAYMENT_REQUESTED — REPAIR_DONE 전이 시 고객 수신. */
public record PaymentRequestedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        Integer totalRepairCost
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.PAYMENT_REQUESTED;
    }
}
