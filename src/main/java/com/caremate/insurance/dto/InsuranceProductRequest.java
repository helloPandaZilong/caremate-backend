package com.caremate.insurance.dto;

import com.caremate.insurance.entity.InsuranceProduct;
import jakarta.validation.constraints.*;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
public class InsuranceProductRequest {

    @NotBlank
    @Size(max = 100)
    private String productName;

    @NotBlank
    @Pattern(regexp = "TELECOM|CARD")
    private String providerType;

    @NotBlank
    @Size(max = 100)
    private String providerName;

    @NotNull
    @Min(1)
    private Integer billingCycleMonths;

    @NotNull
    @PositiveOrZero
    private Integer billingAmount;

    @NotNull
    @PositiveOrZero
    private Integer monthlyFeeEquivalent;

    @NotNull
    @PositiveOrZero
    private Integer coveragePerIncident;

    @NotNull
    @PositiveOrZero
    private Integer annualLimit;

    @NotNull
    @Min(0)
    private Integer annualClaimLimit;

    @NotBlank
    @Pattern(regexp = "FIXED|RATE")
    private String selfPayType;

    @NotNull
    @PositiveOrZero
    private Integer selfPayAmount;

    @NotNull
    @DecimalMin("0.00")
    @DecimalMax("100.00") private BigDecimal selfPayRate;

    @NotNull
    @PositiveOrZero
    private Integer minSelfPayAmount;

    @NotBlank
    @Pattern(regexp = "WEBSITE|KAKAO")
    private String claimChannelType;

    @NotBlank
    @Size(max = 255)
    private String claimChannelValue;

    @Size(max = 255)
    private String summaryNote;

    public InsuranceProduct toEntity() {
        return InsuranceProduct.builder()
                .productName(productName).providerType(providerType).providerName(providerName)
                .billingCycleMonths(billingCycleMonths).billingAmount(billingAmount)
                .monthlyFeeEquivalent(monthlyFeeEquivalent).coveragePerIncident(coveragePerIncident)
                .annualLimit(annualLimit).annualClaimLimit(annualClaimLimit)
                .selfPayType(selfPayType).selfPayAmount(selfPayAmount).selfPayRate(selfPayRate)
                .minSelfPayAmount(minSelfPayAmount).claimChannelType(claimChannelType)
                .claimChannelValue(claimChannelValue).summaryNote(summaryNote)
                .build();
    }
}
