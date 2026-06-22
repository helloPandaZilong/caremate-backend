package com.caremate.dashboard.dto;

import java.time.LocalDateTime;
import java.util.List;

public record DashboardResponse(
        long receivedCount,
        long inRepairCount,
        long repairDoneCountToday,
        List<RecentOrderItem> recentOrders
) {
    public record RecentOrderItem(
            Long id,
            String orderNo,
            String customerName,
            String status,
            LocalDateTime reservedVisitAt,
            LocalDateTime createdAt
    ) {
    }
}
