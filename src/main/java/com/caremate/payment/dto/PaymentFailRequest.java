package com.caremate.payment.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class PaymentFailRequest {

    @NotNull(message = "주문 ID는 필수입니다.")
    private Long orderId;

    private String errorCode;    // PG사 오류 코드
    private String errorMessage; // PG사 오류 메시지
}
