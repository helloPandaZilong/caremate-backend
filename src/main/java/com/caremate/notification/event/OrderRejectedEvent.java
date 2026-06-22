package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

/** 수리점 반려 */
public record OrderRejectedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        String reason
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.ORDER_REJECTED;
    }
}
