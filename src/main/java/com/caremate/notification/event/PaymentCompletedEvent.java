package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/** PAYMENT_COMPLETED — 결제 완료 시 수리점 수신. */
public record PaymentCompletedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        Integer totalPaidAmount
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.PAYMENT_COMPLETED;
    }
}
