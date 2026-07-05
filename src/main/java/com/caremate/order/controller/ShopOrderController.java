package com.caremate.order.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.order.dto.*;
import com.caremate.order.entity.OrderStatus;
import com.caremate.order.service.ShopOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * 접수 목록·상세·상태 전이 API (API정의서 6장)
 */
@RestController
@RequestMapping("/api/shop/orders")
@RequiredArgsConstructor
@PreAuthorize("hasRole('REPAIR_SHOP')")
public class ShopOrderController {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final ShopOrderService shopOrderService;

    @GetMapping
    public ApiResponse<Page<OrderListItemResponse>> getOrders(
            @RequestParam(required = false) List<OrderStatus> status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String customerName,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize);
        return ApiResponse.success(shopOrderService.getOrders(status, dateFrom, dateTo, customerName, pageable));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderDetailResponse> getOrderDetail(@PathVariable Long orderId) {
        return ApiResponse.success(shopOrderService.getOrderDetail(orderId));
    }

    @GetMapping("/{orderId}/status-histories")
    public ApiResponse<List<StatusHistoryItemResponse>> getStatusHistories(@PathVariable Long orderId) {
        return ApiResponse.success(shopOrderService.getStatusHistories(orderId));
    }

    @PatchMapping("/{orderId}/accept")
    public ApiResponse<OrderStatusChangeResponse> accept(@PathVariable Long orderId) {
        return ApiResponse.success(shopOrderService.accept(orderId));
    }

    @PatchMapping("/{orderId}/reject")
    public ApiResponse<OrderStatusChangeResponse> reject(@PathVariable Long orderId,
                                                           @Valid @RequestBody RejectOrderRequest request) {
        return ApiResponse.success(shopOrderService.reject(orderId, request));
    }

    @PatchMapping("/{orderId}/start-repair")
    public ApiResponse<OrderStatusChangeResponse> startRepair(@PathVariable Long orderId) {
        return ApiResponse.success(shopOrderService.startRepair(orderId));
    }

    @PatchMapping("/{orderId}/no-show")
    public ApiResponse<OrderStatusChangeResponse> manualNoShow(@PathVariable Long orderId) {
        return ApiResponse.success(shopOrderService.manualNoShow(orderId));
    }

    @PatchMapping("/{orderId}/complete-repair")
    public ApiResponse<OrderStatusChangeResponse> completeRepair(@PathVariable Long orderId) {
        return ApiResponse.success(shopOrderService.completeRepair(orderId));
    }

    @PatchMapping("/{orderId}/repair-impossible")
    public ApiResponse<OrderStatusChangeResponse> repairImpossible(
            @PathVariable Long orderId,
            @Valid @RequestBody RejectOrderRequest request
    ) {
        return ApiResponse.success(shopOrderService.repairImpossible(orderId, request));
    }
}
