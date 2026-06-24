package com.caremate.settlement.engine;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class SettlementResult {

    private List<ClaimResult> claimResults;   // claim_order별 결과
    private int totalExpectedRefundAmount;    // 예상 환급액 합계 → payments.expected_refund_amount 갱신용
    private boolean success;

    @Getter
    @Builder
    public static class ClaimResult {
        private Long claimId;       // insurance_claims.id
        private int claimOrder;     // 1=통신사, 2=카드사
        private int expectedAmount; // 개별 예상 환급액
        private String status;      // CALCULATED
    }
}
