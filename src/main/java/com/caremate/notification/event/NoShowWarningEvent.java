package com.caremate.notification.event;

import com.caremate.notification.domain.NotificationType;

import java.time.LocalDateTime;

/**
 * NO_SHOW_WARNING
 * 예약시간 +1시간 경과 후에도 ACCEPTED 상태인 경우,
 * 자동 NO_SHOW 처리 1시간 전에 수리점에게 발송하는 경고 알림.
 */
public record NoShowWarningEvent(
        Long recipientMemberId,
        Long repairOrderId,
        String orderNo,
        LocalDateTime reservedVisitAt,
        LocalDateTime noShowAt
) implements NotificationEvent {

    @Override
    public NotificationType type() {
        return NotificationType.NO_SHOW_WARNING;
    }
}