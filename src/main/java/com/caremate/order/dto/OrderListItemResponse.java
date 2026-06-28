package com.caremate.order.dto;

import java.time.LocalDateTime;

public record OrderListItemResponse(
        Long id,
        String orderNo,
        String customerName,
        String status,
        LocalDateTime reservedVisitAt,
        LocalDateTime createdAt,
        String damageDescription
) {
}
