package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/** CLAIM_DISPATCH_SUCCESS — CLAIM_COMPLETED 전이 시 고객 수신. */
public record ClaimDispatchSuccessEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        String packageUrl
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.CLAIM_DISPATCH_SUCCESS;
    }
}
