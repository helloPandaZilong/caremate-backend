package com.caremate.batch.controller;

import com.caremate.batch.dto.*;
import com.caremate.batch.service.*;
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
    private final AdminBatchLogService adminBatchLogService;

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
     */
    @PostMapping("/batch/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BatchRunResponse>> runBatch(
            @RequestBody @Valid BatchRunRequest request) {

        return ResponseEntity.ok(ApiResponse.success(adminBatchService.runBatch(request)));
    }

    /**
     * 배치 실행 로그 조회
     * GET /api/admin/settlements/batch/logs
     */
    @GetMapping("/batch/logs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<BatchExecutionLogResponse>>> getBatchLogs() {

        return ResponseEntity.ok(ApiResponse.success(adminBatchLogService.getBatchLogs()));
    }
}
