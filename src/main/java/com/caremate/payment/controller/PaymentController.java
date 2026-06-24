package com.caremate.payment.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.payment.dto.*;
import com.caremate.payment.service.*;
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
    private final PaymentReceiptService paymentReceiptService;
    private final PaymentCancelService paymentCancelService;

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
     */
    @PostMapping("/fail")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentFailResponse>> fail(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid PaymentFailRequest request) {

        return ResponseEntity.ok(ApiResponse.success(paymentFailService.fail(memberId, request)));
    }

    /**
     * 결제 영수증 조회
     * GET /api/customer/payments/{paymentId}/receipt
     */
    @GetMapping("/{paymentId}/receipt")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentReceiptResponse>> getReceipt(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long paymentId) {

        return ResponseEntity.ok(ApiResponse.success(paymentReceiptService.getReceipt(memberId, paymentId)));
    }

    /**
     * 결제 취소·환불
     * POST /api/customer/payments/{paymentId}/cancel
     * - PAYMENT_COMPLETED 까지만 허용
     * - CLAIM_REQUESTED 이후 409 INVALID_STATE_TRANSITION
     */
    @PostMapping("/{paymentId}/cancel")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentCancelResponse>> cancel(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long paymentId) {

        return ResponseEntity.ok(ApiResponse.success(paymentCancelService.cancel(memberId, paymentId)));
    }
}
