package com.caremate.payment.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class PaymentReceiptResponse {

    private Long paymentId;
    private Long orderId;
    private String orderNo;
    private int totalPaidAmount;          // 실제 결제한 총수리비
    private int expectedRefundAmount;     // 총 예상 환급액
    private String paymentMethod;         // PG
    private String pgReceiptUrl;          // PG 영수증 URL
    private LocalDateTime paidAt;         // 결제 승인 일시
}
