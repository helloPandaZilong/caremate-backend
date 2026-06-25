package com.caremate.batch.controller;

import com.caremate.batch.dto.AdminSettlementStatsResponse;
import com.caremate.batch.service.AdminSettlementService;
import com.caremate.global.response.ApiResponse;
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

    /**
     * 관리자 정산 통계
     * GET /api/admin/settlements/monthly?yearMonth=2026-06
     * - yearMonth 없으면 전체 조회
     */
    @GetMapping("/monthly")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<AdminSettlementStatsResponse>>> getMonthlyStats(
            @RequestParam(required = false) String yearMonth) {

        return ResponseEntity.ok(ApiResponse.success(
                adminSettlementService.getMonthlyStats(yearMonth)));
    }
}
