package com.caremate.payment.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentFailResponse {

    private Long orderId;     // 주문 ID
    private String orderNo;   // 주문번호
    private String status;    // REPAIR_DONE (결제 실패 후 유지되는 상태)
}
