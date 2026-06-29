package com.caremate.repair.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.repair.service.GeminiService;
import com.caremate.repair.service.RepairFileParserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 수리 결과 파일(Excel/CSV) 업로드 → AI 파싱 API
 * POST /api/shop/reports/parse-file
 */
@RestController
@RequestMapping("/api/shop/reports")
@RequiredArgsConstructor
@PreAuthorize("hasRole('REPAIR_SHOP')")
public class RepairReportParseController {

    private final RepairFileParserService fileParserService;
    private final GeminiService geminiService;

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
}
