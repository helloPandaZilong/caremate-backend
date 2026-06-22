package com.caremate.payment.controller;

import com.caremate.global.response.ApiResponse;
import com.caremate.payment.dto.PaymentReadyRequest;
import com.caremate.payment.dto.PaymentReadyResponse;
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
}
