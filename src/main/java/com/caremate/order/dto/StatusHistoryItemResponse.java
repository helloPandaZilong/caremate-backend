package com.caremate.order.dto;

import java.time.LocalDateTime;

public record StatusHistoryItemResponse(
        String previousStatus,
        String changedStatus,
        Long changedBy,
        String note,
        LocalDateTime changedAt
) {
}
