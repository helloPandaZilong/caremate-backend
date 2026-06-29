package com.caremate.claim.controller;

import com.caremate.claim.dto.ClaimMonitoringResponse;
import com.caremate.claim.dto.ClaimRetryRequest;
import com.caremate.claim.dto.ClaimRetryResponse;
import com.caremate.claim.service.ClaimMonitoringService;
import com.caremate.claim.service.ClaimRetryService;
import com.caremate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * 관리자 청구 패키지 관제 API.
 *
 *   GET  /api/admin/claims/monitoring        — 청구 패키지 생성 현황·실패율
 *   POST /api/admin/claims/packages/retry    — 청구 패키지 실패 재시도
 */
@RestController
@RequestMapping("/api/admin/claims")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminClaimController {

    private final ClaimMonitoringService claimMonitoringService;
    private final ClaimRetryService claimRetryService;

    /**
     * 청구 패키지 생성 현황·실패율 조회.
     * GET /api/admin/claims/monitoring
     */
    @GetMapping("/monitoring")
    public ResponseEntity<ApiResponse<ClaimMonitoringResponse>> getMonitoring() {
        return ResponseEntity.ok(ApiResponse.success(claimMonitoringService.getMonitoring()));
    }

    /**
     * 청구 패키지 실패 재시도.
     * POST /api/admin/claims/packages/retry
     *
     * body: { "orderIds": [] }          → 실패 건 전체 재시도
     * body: { "orderIds": [101, 102] }  → 지정 건만 재시도
     */
    @PostMapping("/packages/retry")
    public ResponseEntity<ApiResponse<ClaimRetryResponse>> retry(
            @RequestBody(required = false) ClaimRetryRequest request) {

        if (request == null) {
            request = new ClaimRetryRequest();
        }
        return ResponseEntity.ok(ApiResponse.success(claimRetryService.retry(request)));
    }
}

