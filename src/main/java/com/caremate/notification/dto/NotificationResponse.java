package com.caremate.notification.dto;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.domain.NotificationType;
import com.caremate.notification.support.KstDateTimes;

import java.time.OffsetDateTime;

public record NotificationResponse(
        Long id,
        Long repairOrderId,
        NotificationType type,
        String message,
        boolean isRead,
        OffsetDateTime createdAt
) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getRepairOrderId(),
                notification.getType(),
                notification.getMessage(),
                notification.isRead(),
                KstDateTimes.toKst(notification.getCreatedAt())
        );
    }
}
