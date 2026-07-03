package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

public record BatchFailedEvent(
        Long recipientMemberId,
        String settlementMonth,
        String reason
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.BATCH_FAILED;
    }

    @Override
    public Long repairOrderId() {
        return null;
    }
}