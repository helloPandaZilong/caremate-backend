package com.caremate.settlement.dto;

import com.caremate.settlement.entity.InsuranceClaim;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * 기능 B(결제 후 조회 - 예상 보험금 내역 응답)
 *
 * GET /api/customer/repair-orders/{orderId}/insurance-claims,
 * GET /api/customer/insurance-claims?page=0&size=20 내 청구 내역 목록 에서 사용.
 *
 */
@Getter
@Builder
public class InsuranceClaimResponse {

    private final Long claimId;
    private Long paymentId;
    private final int claimOrder;     // 1=통신사, 2=카드사
    private final int baseAmount;     // 산식 기준 금액
    private final int expectedAmount; // 예상 환급액 (화면 핵심 숫자)
    private final String status;      // CALCULATED / PACKAGE_READY / SETTLED / VOID
    private final String claimMonth;  // 정산 연월 (예: 2026-06)
    private LocalDateTime createdAt;

    public static InsuranceClaimResponse from(InsuranceClaim claim) {
        return InsuranceClaimResponse.builder()
                .claimId(claim.getId())
                .paymentId(claim.getPaymentId())
                .claimOrder(claim.getClaimOrder())
                .baseAmount(claim.getBaseAmount())
                .expectedAmount(claim.getExpectedAmount())
                .status(claim.getStatus().name())
                .claimMonth(claim.getClaimMonth())
                .createdAt(claim.getCreatedAt())
                .build();
    }
}