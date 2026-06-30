package com.caremate.payment.dto;

import com.caremate.settlement.entity.InsuranceClaim;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CustomerInsuranceClaimResponse {

    private Long claimId;
    private Long paymentId;
    private int claimOrder;          // 1=통신사, 2=카드사
    private int baseAmount;          // 산식 입력 기준 금액
    private int expectedAmount;      // 예상 환급액
    private String status;           // CALCULATED / PACKAGE_READY / SETTLED / VOID
    private String claimMonth;       // 정산 연월 (예: 2026-06)
    private LocalDateTime createdAt;

    public static CustomerInsuranceClaimResponse from(InsuranceClaim claim) {
        return CustomerInsuranceClaimResponse.builder()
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
