package com.caremate.order.dto;

public record OrderStatusChangeResponse(
        Long orderId,
        String previousStatus,
        String status
) {
}
