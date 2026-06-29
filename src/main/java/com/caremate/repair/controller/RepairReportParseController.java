package com.caremate.repair.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.global.security.AuthUtil;
import com.caremate.repair.dto.ReportFeedbackRequest;
import com.caremate.repair.service.AiParseLogService;
import com.caremate.repair.service.GeminiService;
import com.caremate.repair.service.RepairFileParserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 수리 결과 파일(Excel/CSV) 업로드 → AI 파싱 API
 * POST /api/shop/reports/parse-file
 * POST /api/shop/reports/feedback
 */
@RestController
@RequestMapping("/api/shop/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('REPAIR_SHOP')")
public class RepairReportParseController {

    private final RepairFileParserService fileParserService;
    private final GeminiService geminiService;
    private final AiParseLogService aiParseLogService;

    /**
     * 수리 결과 파일을 업로드하면 Gemini가 분석하여 정형 JSON 반환.
     * 프론트엔드는 반환된 JSON으로 리포트 작성 폼을 자동으로 채운다.
     */
    @PostMapping("/parse-file")
    public ApiResponse<String> parseRepairFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "customerName", required = false) String customerName,
            @RequestParam(value = "deviceModel",  required = false) String deviceModel,
            @RequestParam(value = "damageDesc",   required = false) String damageDesc) {
        String fileText = fileParserService.parse(file);
        String result = geminiService.parseRepairData(fileText, customerName, deviceModel, damageDesc);
        return ApiResponse.success(result);
    }

    /**
     * 리포트 제출 시 AI 원본(aiDraft)과 최종 제출값(finalData)을 저장.
     * 보정된 필드를 자동 집계하여 MongoDB ai_parse_logs에 기록한다.
     */
    @PostMapping("/feedback")
    public ResponseEntity<ApiResponse<Void>> saveFeedback(
            @AuthenticationPrincipal Long shopMemberId,
            @RequestBody ReportFeedbackRequest request) {
        aiParseLogService.saveFeedback(shopMemberId, request);
        return ResponseEntity.ok(ApiResponse.success());
    }
}
