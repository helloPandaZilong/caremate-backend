package com.caremate.admin.controller;

import com.caremate.admin.dto.AiAccuracyStatsResponse;
import com.caremate.admin.service.AdminAiAccuracyService;
import com.caremate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/ai-accuracy")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminAiAccuracyController {

    private final AdminAiAccuracyService adminAiAccuracyService;

    /**
     * AI 파싱 정확도 현황 조회
     * GET /api/admin/ai-accuracy
     */
    @GetMapping
    public ResponseEntity<ApiResponse<AiAccuracyStatsResponse>> getStats() {
        return ResponseEntity.ok(ApiResponse.success(adminAiAccuracyService.getStats()));
    }
}
