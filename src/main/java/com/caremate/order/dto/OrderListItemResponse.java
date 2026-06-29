package com.caremate.order.dto;

import com.caremate.order.entity.OrderStatus;

import java.time.LocalDateTime;

public record OrderListItemResponse(
        Long id,
        String orderNo,
        String customerName,
        OrderStatus status,
        LocalDateTime reservedVisitAt,
        LocalDateTime createdAt,
        String damageDescription
) {
}
