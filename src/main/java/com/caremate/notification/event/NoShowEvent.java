package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

import java.time.LocalDateTime;

/** NO_SHOW — 고객 수신. */
public record NoShowEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        LocalDateTime reservedVisitAt
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.NO_SHOW;
    }
}
