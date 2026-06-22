package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

import java.time.LocalDateTime;

/** 수리점 수락 -> 예약 확정 */
public record OrderAcceptedEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        String shopName,
        String shopAddress,
        LocalDateTime reservedVisitAt
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.ORDER_ACCEPTED;
    }
}
