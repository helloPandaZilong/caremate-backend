package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/** 수리 불가 판정 — 고객에게 발송 */
public record RepairImpossibleEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        String reason
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.REPAIR_IMPOSSIBLE;
    }
}
