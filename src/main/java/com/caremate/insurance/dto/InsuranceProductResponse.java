package com.caremate.insurance.dto;

import com.caremate.insurance.entity.InsuranceProduct;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@Builder
public class InsuranceProductResponse {
    private Long id;
    private String productName;
    private String providerType;
    private String providerName;
    private Integer billingCycleMonths;
    private Integer billingAmount;
    private Integer monthlyFeeEquivalent;
    private Integer coveragePerIncident;
    private Integer annualLimit;
    private Integer annualClaimLimit;
    private String selfPayType;
    private Integer selfPayAmount;
    private BigDecimal selfPayRate;
    private Integer minSelfPayAmount;
    private String claimChannelType;
    private String claimChannelValue;
    private String summaryNote;

    public static InsuranceProductResponse from(InsuranceProduct p) {
        return InsuranceProductResponse.builder()
                .id(p.getId())
                .productName(p.getProductName())
                .providerType(p.getProviderType())
                .providerName(p.getProviderName())
                .billingCycleMonths(p.getBillingCycleMonths())
                .billingAmount(p.getBillingAmount())
                .monthlyFeeEquivalent(p.getMonthlyFeeEquivalent())
                .coveragePerIncident(p.getCoveragePerIncident())
                .annualLimit(p.getAnnualLimit())
                .annualClaimLimit(p.getAnnualClaimLimit())
                .selfPayType(p.getSelfPayType())
                .selfPayAmount(p.getSelfPayAmount())
                .selfPayRate(p.getSelfPayRate())
                .minSelfPayAmount(p.getMinSelfPayAmount())
                .claimChannelType(p.getClaimChannelType())
                .claimChannelValue(p.getClaimChannelValue())
                .summaryNote(p.getSummaryNote())
                .build();
    }
}
