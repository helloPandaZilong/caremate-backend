package com.caremate.batch.controller;

import com.caremate.batch.dto.MonthlySettlementResponse;
import com.caremate.batch.service.MonthlySettlementDetailService;
import com.caremate.batch.service.MonthlySettlementService;
import com.caremate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shop/settlements")
@RequiredArgsConstructor
public class SettlementController {

    private final MonthlySettlementService monthlySettlementService;
    private final MonthlySettlementDetailService monthlySettlementDetailService;

    /**
     * 월별 정산 목록 조회
     * GET /api/shop/settlements
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<MonthlySettlementResponse>>> getMySettlements(
            @AuthenticationPrincipal Long memberId) {

        return ResponseEntity.ok(ApiResponse.success(monthlySettlementService.getMySettlements(memberId)));
    }

    /**
     * 특정 월 정산 상세 조회
     * GET /api/shop/settlements/{settlementMonth}
     * - settlementMonth 형식: 2026-06
     */
    @GetMapping("/{settlementMonth}")
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ResponseEntity<ApiResponse<MonthlySettlementResponse>> getSettlementDetail(
            @AuthenticationPrincipal Long memberId,
            @PathVariable String settlementMonth) {

        return ResponseEntity.ok(ApiResponse.success(
                monthlySettlementDetailService.getSettlementDetail(memberId, settlementMonth)));
    }
}
