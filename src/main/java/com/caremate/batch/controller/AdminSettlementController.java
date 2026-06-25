package com.caremate.batch.controller;

import com.caremate.batch.dto.*;
import com.caremate.batch.service.AdminBatchService;
import com.caremate.batch.service.AdminSettlementService;
import com.caremate.batch.service.AdminShopSettlementService;
import com.caremate.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/settlements")
@RequiredArgsConstructor
public class AdminSettlementController {

    private final AdminSettlementService adminSettlementService;
    private final AdminShopSettlementService adminShopSettlementService;
    private final AdminBatchService adminBatchService;

    /**
     * 관리자 정산 통계
     * GET /api/admin/settlements/monthly?yearMonth=2026-06
     */
    @GetMapping("/monthly")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AdminSettlementStatsResponse>>> getMonthlyStats(
            @RequestParam(required = false) String yearMonth) {

        return ResponseEntity.ok(ApiResponse.success(
                adminSettlementService.getMonthlyStats(yearMonth)));
    }

    /**
     * 수리점 월 정산 상세 조회
     * GET /api/admin/settlements/monthly/{shopId}
     */
    @GetMapping("/monthly/{shopId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AdminShopSettlementDetailResponse>>> getShopSettlements(
            @PathVariable Long shopId) {

        return ResponseEntity.ok(ApiResponse.success(
                adminShopSettlementService.getShopSettlements(shopId)));
    }

    /**
     * 배치 수동 재실행
     * POST /api/admin/settlements/batch/run
     * - 동일 연월 SUCCESS 존재 시 SKIPPED 반환
     */
    @PostMapping("/batch/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BatchRunResponse>> runBatch(
            @RequestBody @Valid BatchRunRequest request) {

        return ResponseEntity.ok(ApiResponse.success(adminBatchService.runBatch(request)));
    }
}
