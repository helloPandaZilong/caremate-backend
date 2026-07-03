package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

public record FeePaymentDueSoonEvent(
        Long recipientMemberId,
        Long settlementId,
        String settlementMonth,
        Long feeAmount,
        String dueDate
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.FEE_PAYMENT_DUE_SOON;
    }

    @Override
    public Long repairOrderId() {
        return null;
    }
}