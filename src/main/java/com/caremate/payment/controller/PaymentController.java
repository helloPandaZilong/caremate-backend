package com.caremate.payment.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.payment.dto.*;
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

    /**
     * 결제 정보 조회
     * GET /api/customer/payments/info/{orderId}
     * - 총수리비 조회 (REPAIR_DONE 이후 상태에서만 가능)
     */
    @GetMapping("/info/{orderId}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentInfoResponse>> getInfo(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long orderId) {

        PaymentInfoResponse response = paymentInfoService.getInfo(memberId, orderId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 결제 준비
     * POST /api/customer/payments/ready
     * - 서버가 paymentKey·orderId·금액을 생성해 반환
     * - FE가 이 값으로 PG SDK 호출
     */
    @PostMapping("/ready")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentReadyResponse>> ready(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid PaymentReadyRequest request) {

        PaymentReadyResponse response = paymentReadyService.ready(memberId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    /**
     * 결제 실패 처리
     * POST /api/customer/payments/fail
     * - PG 결제 실패 시 호출
     * - 상태는 REPAIR_DONE 유지 (별도 전이 없음)
     */
    @PostMapping("/fail")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<ApiResponse<PaymentFailResponse>> fail(
            @AuthenticationPrincipal Long memberId,
            @RequestBody @Valid PaymentFailRequest request) {

        PaymentFailResponse response = paymentFailService.fail(memberId, request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
