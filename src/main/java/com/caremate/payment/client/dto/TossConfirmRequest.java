package com.caremate.payment.client.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 토스페이먼츠 결제 승인 API 요청 본문.
 * POST https://api.tosspayments.com/v1/payments/confirm
 */
@Getter
@Builder
public class TossConfirmRequest {

    private String paymentKey;
    private String orderId;   // 토스 기준 orderId = 우리 시스템의 repair_orders.order_no
    private Integer amount;
}
