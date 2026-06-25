package com.caremate.notification.dto;

import com.caremate.notification.domain.Notification;
import com.caremate.notification.domain.NotificationType;
import com.caremate.notification.support.KstDateTimes;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/** MD 18.7 SSE data payload. */
public record SsePayload(
        Long id,
        NotificationType type,
        Long repairOrderId,
        String message,
        String createdAt
) {
    public static SsePayload from(Notification notification) {
        return new SsePayload(
                notification.getId(),
                notification.getType(),
                notification.getRepairOrderId(),
                notification.getMessage(),
                KstDateTimes.toKst(notification.getCreatedAt())
                        .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
        );
    }
}
