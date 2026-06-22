package com.caremate.payment.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.payment.dto.*;
import com.caremate.payment.service.PaymentConfirmService;
import com.caremate.payment.service.PaymentFailService;
import com.caremate.payment.service.PaymentInfoService;
import com.caremate.payment.service.PaymentReadyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/customer/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentReadyService paymentReadyService;
    private final PaymentInfoService paymentInfoService;
    private final PaymentFailService paymentFailService;
    private final PaymentConfirmService paymentConfirmService;

    /**
     * 결제 정보 조회
     * GET /api/customer/payments/info/{orderId}
     */
    @GetMapping("/info/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentInfoResponse>> getInfo(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long orderId) {

        return ResponseEntity.ok(ApiResponse.success(paymentInfoService.getInfo(memberId, orderId)));
    }

    /**
     * 결제 준비
     * POST /api/customer/payments/ready
     */
    @PostMapping("/ready")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentReadyResponse>> ready(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid PaymentReadyRequest request) {

        return ResponseEntity.ok(ApiResponse.success(paymentReadyService.ready(memberId, request)));
    }

    /**
     * 결제 승인 콜백
     * POST /api/customer/payments/confirm
     * - PG 재검증 + 단일 @Transactional (9.5)
     * - SettlementEngine 호출 (5번)
     */
    @PostMapping("/confirm")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentConfirmResponse>> confirm(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid PaymentConfirmRequest request) {

        return ResponseEntity.ok(ApiResponse.success(paymentConfirmService.confirm(memberId, request)));
    }

    /**
     * 결제 실패 처리
     * POST /api/customer/payments/fail
     * - 상태는 REPAIR_DONE 유지
     */
    @PostMapping("/fail")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentFailResponse>> fail(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid PaymentFailRequest request) {

        return ResponseEntity.ok(ApiResponse.success(paymentFailService.fail(memberId, request)));
    }
}
