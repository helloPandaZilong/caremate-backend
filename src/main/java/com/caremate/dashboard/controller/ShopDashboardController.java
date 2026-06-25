package com.caremate.dashboard.controller;

import com.caremate.dashboard.dto.DashboardResponse;
import com.caremate.dashboard.service.ShopDashboardService;
import com.caremate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/shop/dashboard - 수신건/수리중/오늘완료건수 + 최근 접수 미리보기
 */
@RestController
@RequestMapping("/api/shop/dashboard")
@RequiredArgsConstructor
@PreAuthorize("hasRole('REPAIR_SHOP')")
public class ShopDashboardController {

    private final ShopDashboardService shopDashboardService;

    @GetMapping
    public ApiResponse<DashboardResponse> getDashboard() {
        return ApiResponse.success(shopDashboardService.getDashboard());
    }
}
