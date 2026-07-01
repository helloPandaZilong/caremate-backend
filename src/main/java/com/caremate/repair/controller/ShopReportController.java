package com.caremate.repair.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.repair.dto.GetReportResponse;
import com.caremate.repair.dto.SaveReportRequest;
import com.caremate.repair.service.ShopReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/shop/orders/{orderId}/report")
@PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
@RequiredArgsConstructor
public class ShopReportController {

    private final ShopReportService shopReportService;

    /**
     * 수리 리포트 조회
     * GET /api/shop/orders/{orderId}/report
     * 리포트가 없으면 data: null 반환
     */
    @GetMapping
    public ResponseEntity<ApiResponse<GetReportResponse>> getReport(
            @PathVariable Long orderId
    ) {
        GetReportResponse report = shopReportService.getReport(orderId);
        return ResponseEntity.ok(ApiResponse.success(report));
    }

    /**
     * 수리 리포트 저장 (upsert)
     * POST /api/shop/orders/{orderId}/report
     */
    @PostMapping
    public ResponseEntity<ApiResponse<Void>> saveReport(
            @PathVariable Long orderId,
            @RequestBody SaveReportRequest request
    ) {
        shopReportService.saveReport(orderId, request);
        return ResponseEntity.ok(ApiResponse.success(null));
    }

    /**
     * 수리 리포트 PDF 즉석 생성 다운로드 (사진 포함)
     * GET /api/shop/orders/{orderId}/report/pdf
     */
    @GetMapping("/pdf")
    public ResponseEntity<Resource> downloadPdf(@PathVariable Long orderId) {
        byte[] pdf = shopReportService.generatePdf(orderId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("수리리포트_" + orderId + ".pdf", StandardCharsets.UTF_8)
                .build());

        return ResponseEntity.ok()
                .headers(headers)
                .body(new ByteArrayResource(pdf));
    }
}
