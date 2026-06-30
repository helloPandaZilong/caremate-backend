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

    public static PolicyResponse from(MemberInsurancePolicy policy, InsuranceProduct product) {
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
                .build();
    }
}
