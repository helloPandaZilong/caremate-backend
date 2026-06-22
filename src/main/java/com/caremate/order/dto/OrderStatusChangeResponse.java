package com.caremate.order.dto;

import com.caremate.order.entity.OrderStatus;

public record OrderStatusChangeResponse(
        Long orderId,
        OrderStatus previousStatus,
        OrderStatus status
) {
}
