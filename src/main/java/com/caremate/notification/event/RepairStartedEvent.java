package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;
// 수리중 알람 - 고객 수신
public record RepairStartedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.REPAIR_STARTED;
    }
}