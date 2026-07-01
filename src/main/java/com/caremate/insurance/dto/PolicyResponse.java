package com.caremate.insurance.dto;

import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.insurance.entity.MemberInsurancePolicy;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Builder
public class PolicyResponse {
    private Long id;
    private Long insuranceProductId;
    private String productName;
    private String providerType;
    private String providerName;
    private String policyNumber;
    private LocalDate startDate;
    private LocalDate endDate;
    private String status;
    private Integer annualClaimCount;
    private Integer annualClaimedAmount;
    private Integer annualClaimLimit;      // 연간 최대 청구 가능 횟수
    private Integer annualLimit;           // 연간 최대 청구 가능 금액
    private Integer remainingClaimCount;   // 잔여 청구 횟수 = annualClaimLimit - annualClaimCount
    private Integer remainingAmount;       // 잔여 청구 금액 = annualLimit - annualClaimedAmount

    public static PolicyResponse from(MemberInsurancePolicy policy, InsuranceProduct product) {
        Integer claimLimit = product != null ? product.getAnnualClaimLimit() : null;
        Integer amountLimit = product != null ? product.getAnnualLimit() : null;

        return PolicyResponse.builder()
                .id(policy.getId())
                .insuranceProductId(policy.getInsuranceProductId())
                .productName(product != null ? product.getProductName() : null)
                .providerType(policy.getProviderType())
                .providerName(product != null ? product.getProviderName() : null)
                .policyNumber(policy.getPolicyNumber())
                .startDate(policy.getStartDate())
                .endDate(policy.getEndDate())
                .status(policy.getStatus())
                .annualClaimCount(policy.getAnnualClaimCount())
                .annualClaimedAmount(policy.getAnnualClaimedAmount())
                .annualClaimLimit(claimLimit)
                .annualLimit(amountLimit)
                .remainingClaimCount(claimLimit != null ? Math.max(0, claimLimit - policy.getAnnualClaimCount()) : null)
                .remainingAmount(amountLimit != null ? Math.max(0, amountLimit - policy.getAnnualClaimedAmount()) : null)
                .build();
    }
}
