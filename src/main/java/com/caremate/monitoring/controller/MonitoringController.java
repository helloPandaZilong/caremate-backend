package com.caremate.monitoring.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.monitoring.dto.RepairOrderStatusHistoriesResponse;
import com.caremate.monitoring.service.OrderStatusHistoryService;
import com.caremate.notification.service.CurrentMemberProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** MD 10.4: GET /api/customer/repair-orders/{orderId}/status-histories. */
@RestController
@RequestMapping("/api/customer/repair-orders")
@RequiredArgsConstructor
public class MonitoringController {

    private final OrderStatusHistoryService orderStatusHistoryService;
    private final CurrentMemberProvider currentMemberProvider;

    @GetMapping("/{orderId}/status-histories")
    public ResponseEntity<ApiResponse<RepairOrderStatusHistoriesResponse>> getStatusHistories(@PathVariable Long orderId) {
        Long memberId = currentMemberProvider.currentMemberId();
        return ResponseEntity.ok(ApiResponse.success(orderStatusHistoryService.getCustomerStatusHistories(memberId, orderId)));
    }
}
