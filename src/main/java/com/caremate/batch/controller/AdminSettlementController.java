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

@SuppressWarnings("unused")
@RestController
@RequestMapping("/api/admin/settlements")
@RequiredArgsConstructor
public class AdminSettlementController {

    private final AdminSettlementService adminSettlementService;
    private final AdminShopSettlementService adminShopSettlementService;
    private final AdminBatchService adminBatchService;
    private final AdminBatchLogService adminBatchLogService;
    private final AdminCommissionBillingService adminCommissionBillingService;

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

    /**
     * 수수료 청구 현황 페이징 조회
     * GET /api/admin/settlements/commission?yearMonth=2026-06&page=0&size=10
     */
    @GetMapping("/commission")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CommissionBillingPageResponse>> getCommissionBillings(
            @RequestParam String yearMonth,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(ApiResponse.success(
                adminCommissionBillingService.getCommissionBillings(yearMonth, page, size)));
    }

    /**
     * 개별 수리점 청구 발송 (PENDING/OVERDUE → NOTIFIED)
     * POST /api/admin/settlements/commission/{settlementId}/notify
     */
    @PostMapping("/commission/{settlementId}/notify")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CommissionBillingResponse>> notifyShop(
            @PathVariable Long settlementId) {
        return ResponseEntity.ok(ApiResponse.success(
                adminCommissionBillingService.notifyShop(settlementId)));
    }

    /**
     * PENDING 전체 일괄 청구 발송
     * POST /api/admin/settlements/commission/notify-all?yearMonth=2026-06
     */
    @PostMapping("/commission/notify-all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<CommissionBillingResponse>>> notifyAllPending(
            @RequestParam String yearMonth) {
        return ResponseEntity.ok(ApiResponse.success(
                adminCommissionBillingService.notifyAllPending(yearMonth)));
    }

    /**
     * 수리점 수수료율 변경
     * PUT /api/admin/settlements/commission/shop/{shopId}/fee-rate?feeRate=12
     */
    @PutMapping("/commission/shop/{shopId}/fee-rate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> updateShopFeeRate(
            @PathVariable Long shopId,
            @RequestParam int feeRate) {
        adminCommissionBillingService.updateShopFeeRate(shopId, feeRate);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * 납부 기한 변경
     * PUT /api/admin/settlements/commission/{settlementId}/due-date?dueDate=2026-07-10
     */
    @PutMapping("/commission/{settlementId}/due-date")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CommissionBillingResponse>> updateDueDate(
            @PathVariable Long settlementId,
            @RequestParam String dueDate) {
        return ResponseEntity.ok(ApiResponse.success(
                adminCommissionBillingService.updateDueDate(settlementId, dueDate)));
    }
}
