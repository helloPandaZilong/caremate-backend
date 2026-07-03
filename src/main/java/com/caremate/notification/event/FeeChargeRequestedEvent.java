package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

public record FeeChargeRequestedEvent(
        Long recipientMemberId,
        Long settlementId,
        String settlementMonth,
        Long feeAmount,
        String dueDate
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.FEE_CHARGE_REQUESTED;
    }

    @Override
    public Long repairOrderId() {
        return null;
    }
}