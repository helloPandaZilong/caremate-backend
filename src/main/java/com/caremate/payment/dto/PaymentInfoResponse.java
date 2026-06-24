package com.caremate.payment.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PaymentInfoResponse {

    private Long orderId;           // 주문 ID
    private String orderNo;         // 주문번호 (예: CM-20260618-0042)
    private int totalRepairCost;    // 총수리비 (결제해야 할 금액)
    private String status;          // 현재 주문 상태
}
