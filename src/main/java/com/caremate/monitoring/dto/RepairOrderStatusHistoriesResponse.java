package com.caremate.monitoring.dto;

import java.util.List;

/**
 * GET /api/customer/repair-orders/{orderId}/status-histories 응답 data.
 * MD API명은 status-histories이며, UI가 바로 스테퍼를 그릴 수 있게 milestones도 함께 제공한다.
 */
public record RepairOrderStatusHistoriesResponse(
        Long orderId,
        String currentStatus,
        List<TimelineMilestoneResponse> milestones,
        List<OrderStatusHistoryResponse> histories
) {}
