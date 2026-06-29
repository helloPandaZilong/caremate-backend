package com.caremate.monitoring.dto;

import com.caremate.notification.support.KstDateTimes;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;

/** MD 10.4 고객 상태 이력 응답. */
public record OrderStatusHistoryResponse(
        Long id,
        Long repairOrderId,
        String previousStatus,
        String changedStatus,
        Long changedBy,
        String note,
        OffsetDateTime changedAt
) {
    public static OrderStatusHistoryResponse of(Long id,
                                                Long repairOrderId,
                                                String previousStatus,
                                                String changedStatus,
                                                Long changedBy,
                                                String note,
                                                LocalDateTime changedAt) {
        return new OrderStatusHistoryResponse(
                id,
                repairOrderId,
                previousStatus,
                changedStatus,
                changedBy,
                note,
                KstDateTimes.toKst(changedAt)
        );
    }
}
