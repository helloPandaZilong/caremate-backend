package com.caremate.batch.controller;

import com.caremate.batch.dto.MonthlySettlementResponse;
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

    /**
     * 월별 정산 목록 조회
     * GET /api/shop/settlements
     * - 본인 수리점의 월별 매출 정산 목록 (최신순)
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<MonthlySettlementResponse>>> getMySettlements(
            @AuthenticationPrincipal Long memberId) {

        return ResponseEntity.ok(ApiResponse.success(monthlySettlementService.getMySettlements(memberId)));
    }
}
