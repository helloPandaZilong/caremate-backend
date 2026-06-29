package com.caremate.order.dto;

import com.caremate.order.entity.OrderStatus;

import java.time.LocalDateTime;

public record StatusHistoryItemResponse(
        OrderStatus previousStatus,
        OrderStatus changedStatus,
        Long changedBy,
        String note,
        LocalDateTime changedAt
) {
}
