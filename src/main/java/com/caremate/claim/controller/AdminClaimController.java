package com.caremate.claim.controller;

import com.caremate.claim.dto.ClaimMonitoringResponse;
import com.caremate.claim.service.ClaimMonitoringService;
import com.caremate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/claims")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminClaimController {

    private final ClaimMonitoringService claimMonitoringService;

    /**
     * 청구 패키지 생성 현황·실패율 조회.
     * GET /api/admin/claims/monitoring
     */
    @GetMapping("/monitoring")
    public ResponseEntity<ApiResponse<ClaimMonitoringResponse>> getMonitoring() {
        return ResponseEntity.ok(ApiResponse.success(claimMonitoringService.getMonitoring()));
    }
}
