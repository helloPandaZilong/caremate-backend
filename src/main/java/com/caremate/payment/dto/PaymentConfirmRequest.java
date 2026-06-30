package com.caremate.payment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PaymentConfirmRequest {

    @NotNull(message = "주문 ID는 필수입니다.")
    private Long orderId;

    @NotBlank(message = "PG 결제 식별자는 필수입니다.")
    private String paymentKey;

    // 토스 successUrl 리다이렉트 쿼리파라미터의 orderId 그대로(ready 응답의 tossOrderId와 동일해야 함).
    // ready 단계에서 매 결제 시도마다 새로 발급한 값이라 repair_orders.order_no와 다르다.
    @NotBlank(message = "토스 주문 식별자는 필수입니다.")
    private String tossOrderId;

    @NotNull(message = "결제 금액은 필수입니다.")
    @Positive(message = "결제 금액은 0보다 커야 합니다.")
    private Integer amount;
}
