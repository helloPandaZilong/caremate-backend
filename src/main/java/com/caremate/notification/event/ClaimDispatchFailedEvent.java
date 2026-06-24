package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/** CLAIM_DISPATCH_FAILED — 패키지 생성 실패 시 고객, 관리자 수신. */
public record ClaimDispatchFailedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        String failureReason
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.CLAIM_DISPATCH_FAILED;
    }
}
