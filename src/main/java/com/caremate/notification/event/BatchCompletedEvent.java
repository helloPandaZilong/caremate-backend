package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/** BATCH_COMPLETED — 월말 배치 완료 시 수리점 수신. */
public record BatchCompletedEvent(
        Long recipientMemberId,
        String settlementMonth,
        Integer orderCount,
        Long totalPaymentAmount
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.BATCH_COMPLETED;
    }

    @Override
    public Long repairOrderId() {
        return null;
    }
}
