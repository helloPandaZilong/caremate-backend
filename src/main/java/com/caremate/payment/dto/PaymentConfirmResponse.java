package com.caremate.payment.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class PaymentConfirmResponse {

    private Long paymentId;
    private String status;               // PAYMENT_COMPLETED
    private String pgReceiptUrl;
    private int expectedRefundAmount;    // 총 예상 환급액
    private List<ClaimSummary> claims;   // 보험사별 예상 환급 내역

    @Getter
    @Builder
    public static class ClaimSummary {
        private Long claimId;
        private String providerType;    // TELECOM / CARD
        private int claimOrder;         // 1=통신사, 2=카드사
        private int expectedAmount;
    }
}
