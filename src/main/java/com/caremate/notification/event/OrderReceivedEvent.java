package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

import java.time.LocalDateTime;

/** 접수 완료 알림 */
public record OrderReceivedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        String shopName,
        LocalDateTime reservedVisitAt
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.ORDER_RECEIVED;
    }
}
