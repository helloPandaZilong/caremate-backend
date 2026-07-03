package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

public record ClaimRequestedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.CLAIM_REQUESTED;
    }
}