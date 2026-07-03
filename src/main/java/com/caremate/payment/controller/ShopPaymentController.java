package com.caremate.payment.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.global.response.PageResponse;
import com.caremate.payment.dto.ShopPaymentHistoryItemResponse;
import com.caremate.payment.service.ShopPaymentHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 수리점 전체 결제 내역 조회 (월 제약 없음, 페이징, 기간/키워드/결제수단 필터) —
 * 정산 화면(SettlementController)과는 별개 엔드포인트.
 */
@RestController
@RequestMapping("/api/shop/payments")
@RequiredArgsConstructor
public class ShopPaymentController {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final ShopPaymentHistoryService shopPaymentHistoryService;

    /**
     * 전체 결제 내역 조회
     * GET /api/shop/payments?page=&size=&dateFrom=&dateTo=&keyword=&paymentMethod=
     * - 월 필터 없음, paidAt 최신순
     * - dateFrom/dateTo: yyyy-MM-dd (paidAt 기준, dateFrom은 00:00:00부터, dateTo는 23:59:59까지 포함)
     * - keyword: 주문번호 또는 고객명 부분일치 검색
     * - paymentMethod: 토스 결제수단 값과 정확히 일치하는 것만 (예: "카드", "휴대폰")
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('REPAIR_SHOP', 'ADMIN')")
    public ApiResponse<PageResponse<ShopPaymentHistoryItemResponse>> getPaymentHistory(
            @AuthenticationPrincipal Long memberId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dateTo,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String paymentMethod,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {

        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(Math.max(page, 0), safeSize);

        LocalDateTime from = (dateFrom != null) ? dateFrom.atStartOfDay() : null;
        LocalDateTime to = (dateTo != null) ? LocalDateTime.of(dateTo, LocalTime.MAX) : null;

        return ApiResponse.success(shopPaymentHistoryService.getPaymentHistory(
                memberId, from, to, keyword, paymentMethod, pageable));
    }
}
