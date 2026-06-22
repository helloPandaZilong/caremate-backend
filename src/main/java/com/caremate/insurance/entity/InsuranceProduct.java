package com.caremate.insurance.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "insurance_products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InsuranceProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_name", nullable = false, length = 100)
    private String productName;

    /** TELECOM / CARD */
    @Column(name = "provider_type", nullable = false, length = 20)
    private String providerType;

    @Column(name = "provider_name", nullable = false, length = 100)
    private String providerName;

    @Column(name = "billing_cycle_months", nullable = false)
    private Integer billingCycleMonths;

    @Column(name = "billing_amount", nullable = false)
    private Integer billingAmount;

    @Column(name = "monthly_fee_equivalent", nullable = false)
    private Integer monthlyFeeEquivalent;

    @Column(name = "coverage_per_incident", nullable = false)
    private Integer coveragePerIncident;

    @Column(name = "annual_limit", nullable = false)
    private Integer annualLimit;

    @Column(name = "annual_claim_limit", nullable = false)
    private Integer annualClaimLimit;

    /** FIXED / RATE */
    @Column(name = "self_pay_type", nullable = false, length = 20)
    private String selfPayType;

    @Column(name = "self_pay_amount", nullable = false)
    private Integer selfPayAmount;

    @Column(name = "self_pay_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal selfPayRate;

    @Column(name = "min_self_pay_amount", nullable = false)
    private Integer minSelfPayAmount;

    /** WEBSITE / KAKAO */
    @Column(name = "claim_channel_type", nullable = false, length = 20)
    private String claimChannelType;

    @Column(name = "claim_channel_value", nullable = false, length = 255)
    private String claimChannelValue;

    @Column(name = "summary_note", length = 255)
    private String summaryNote;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}
