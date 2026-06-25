package com.caremate.insurance.entity;

import jakarta.persistence.*;
import lombok.*;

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

    @Column(name = "provider_type", nullable = false, length = 20)
    private String providerType;   // TELECOM / CARD

    @Column(name = "provider_name", nullable = false, length = 100)
    private String providerName;   // 예: KT, 하나카드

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

    @Column(name = "self_pay_type", nullable = false, length = 20)
    private String selfPayType;       // FIXED / RATE

    @Column(name = "self_pay_amount", nullable = false)
    private Integer selfPayAmount;

    @Column(name = "self_pay_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal selfPayRate;

    @Column(name = "min_self_pay_amount", nullable = false)
    private Integer minSelfPayAmount;

    /** 제출 채널 종류: WEBSITE(URL) / KAKAO(챗봇) */
    @Column(name = "claim_channel_type", nullable = false, length = 20)
    private String claimChannelType;  // WEBSITE / KAKAO

    /** WEBSITE면 제출 URL, KAKAO면 챗봇 채널명 */
    @Column(name = "claim_channel_value", nullable = false, length = 255)
    private String claimChannelValue;

    @Column(name = "summary_note", length = 255)
    private String summaryNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist void prePersist() { this.createdAt = LocalDateTime.now(); }

    @Builder
    private InsuranceProduct(String productName, String providerType, String providerName,
                             Integer billingCycleMonths, Integer billingAmount, Integer monthlyFeeEquivalent,
                             Integer coveragePerIncident, Integer annualLimit, Integer annualClaimLimit,
                             String selfPayType, Integer selfPayAmount, BigDecimal selfPayRate,
                             Integer minSelfPayAmount, String claimChannelType, String claimChannelValue,
                             String summaryNote) {
        this.productName = productName; this.providerType = providerType; this.providerName = providerName;
        this.billingCycleMonths = billingCycleMonths; this.billingAmount = billingAmount;
        this.monthlyFeeEquivalent = monthlyFeeEquivalent; this.coveragePerIncident = coveragePerIncident;
        this.annualLimit = annualLimit; this.annualClaimLimit = annualClaimLimit;
        this.selfPayType = selfPayType; this.selfPayAmount = selfPayAmount; this.selfPayRate = selfPayRate;
        this.minSelfPayAmount = minSelfPayAmount; this.claimChannelType = claimChannelType;
        this.claimChannelValue = claimChannelValue; this.summaryNote = summaryNote;
    }

    // 전체 필드 수정(불변값 아님) — 수정 시 도메인 메서드로만
    public void update(InsuranceProduct src) {
        this.productName = src.productName; this.providerType = src.providerType;
        this.providerName = src.providerName; this.billingCycleMonths = src.billingCycleMonths;
        this.billingAmount = src.billingAmount; this.monthlyFeeEquivalent = src.monthlyFeeEquivalent;
        this.coveragePerIncident = src.coveragePerIncident; this.annualLimit = src.annualLimit;
        this.annualClaimLimit = src.annualClaimLimit; this.selfPayType = src.selfPayType;
        this.selfPayAmount = src.selfPayAmount; this.selfPayRate = src.selfPayRate;
        this.minSelfPayAmount = src.minSelfPayAmount; this.claimChannelType = src.claimChannelType;
        this.claimChannelValue = src.claimChannelValue; this.summaryNote = src.summaryNote;
    }
}