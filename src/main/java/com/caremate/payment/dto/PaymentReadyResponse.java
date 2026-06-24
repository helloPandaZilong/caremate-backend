package com.caremate.payment.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentReadyResponse {

    private Long orderId;        // 주문 ID
    private String orderNo;      // 주문번호 (예: CM-20260618-0042)
    private String paymentKey;   // PG 결제 식별자 (서버 생성, FE가 PG SDK에 전달)
    private int amount;          // 결제 금액 (total_repair_cost)
}
