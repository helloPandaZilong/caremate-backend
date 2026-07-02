package com.caremate.batch.controller;

import com.caremate.batch.dto.MonthlySettlementResponse;
import com.caremate.batch.dto.ShopSettlementOrderItemResponse;
import com.caremate.batch.service.MonthlySettlementDetailService;
import com.caremate.batch.service.MonthlySettlementDownloadService;
import com.caremate.batch.service.MonthlySettlementOrderDetailService;
import com.caremate.batch.service.MonthlySettlementPdfService;
import com.caremate.batch.service.MonthlySettlementService;
import com.caremate.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/shop/settlements")
@RequiredArgsConstructor
public class SettlementController {

    private final MonthlySettlementService monthlySettlementService;
    private final MonthlySettlementDetailService monthlySettlementDetailService;
    private final MonthlySettlementDownloadService monthlySettlementDownloadService;
    private final MonthlySettlementOrderDetailService monthlySettlementOrderDetailService;
    private final MonthlySettlementPdfService monthlySettlementPdfService;

    /**
     * 월별 정산 목록 조회
     * GET /api/shop/settlements
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<MonthlySettlementResponse>>> getMySettlements(
            @AuthenticationPrincipal Long memberId) {

        return ResponseEntity.ok(ApiResponse.success(monthlySettlementService.getMySettlements(memberId)));
    }

    /**
     * 정산 리포트 다운로드 (Excel)
     * GET /api/shop/settlements/{settlementMonth}/download
     */
    @GetMapping("/{settlementMonth}/download")
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ResponseEntity<byte[]> downloadSettlement(
            @AuthenticationPrincipal Long memberId,
            @PathVariable String settlementMonth) {

        byte[] excelData = monthlySettlementDownloadService.downloadExcel(memberId, settlementMonth);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("정산리포트_" + settlementMonth + ".xlsx", StandardCharsets.UTF_8)
                .build());

        return ResponseEntity.ok()
                .headers(headers)
                .body(excelData);
    }

    /**
     * 특정 월 정산 상세 조회
     * GET /api/shop/settlements/{settlementMonth}
     * - settlementMonth 형식: 2026-06
     */
    @GetMapping("/{settlementMonth}")
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ResponseEntity<ApiResponse<MonthlySettlementResponse>> getSettlementDetail(
            @AuthenticationPrincipal Long memberId,
            @PathVariable String settlementMonth) {

        return ResponseEntity.ok(ApiResponse.success(
                monthlySettlementDetailService.getSettlementDetail(memberId, settlementMonth)));
    }

    /**
     * 특정 월 건별(주문별) 결제 내역 조회
     * GET /api/shop/settlements/{settlementMonth}/orders
     * - settlementMonth 형식: 2026-06
     * - payments.paidAt 기준으로 집계 화면의 합계(총 매출·건수)와 정합성이 맞는다.
     */
    @GetMapping("/{settlementMonth}/orders")
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<ShopSettlementOrderItemResponse>>> getSettlementOrders(
            @AuthenticationPrincipal Long memberId,
            @PathVariable String settlementMonth) {

        return ResponseEntity.ok(ApiResponse.success(
                monthlySettlementOrderDetailService.getSettlementOrders(memberId, settlementMonth)));
    }

    /**
     * 정산 리포트 PDF 다운로드 — 화면(SettlementPage.jsx)에 보이는 리포트를 그대로 PDF로 생성.
     * GET /api/shop/settlements/{settlementMonth}/pdf
     * Thymeleaf + openhtmltopdf (claim 도메인과 동일 방식, 서버사이드 렌더링이라 헤드리스 브라우저 불필요)
     */
    @GetMapping("/{settlementMonth}/pdf")
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ResponseEntity<byte[]> downloadSettlementPdf(
            @AuthenticationPrincipal Long memberId,
            @PathVariable String settlementMonth) {

        byte[] pdf = monthlySettlementPdfService.generatePdf(memberId, settlementMonth);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("정산리포트_" + settlementMonth + ".pdf", StandardCharsets.UTF_8)
                .build());

        return ResponseEntity.ok()
                .headers(headers)
                .body(pdf);
    }
}
