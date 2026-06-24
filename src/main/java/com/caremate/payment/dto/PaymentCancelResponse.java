package com.caremate.payment.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentCancelResponse {

    private Long orderId;
    private String orderNo;
    private String status;      // REPAIR_DONE (환불 후 롤백된 상태)
}
