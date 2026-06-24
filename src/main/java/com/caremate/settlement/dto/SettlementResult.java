package com.caremate.settlement.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

/**
 * 기능 A(결제 후 정산 엔진) — 엔진 실행 결과 반환 DTO.
 *
 * SettlementEngine.execute() 의 반환 타입.
 *
 * payment confirm 이 이 객체를 받아
 * payments.expected_refund_amount 갱신과 응답 조립에 사용.
 *
 */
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
