package com.caremate.insurance.dto;

import com.caremate.insurance.entity.InsuranceProduct;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 보험 상품 조회 응답 DTO.
 *
 * 엔티티를 직접 반환하지 않고 이 DTO로 변환하여 반환합니다.
 * 엔티티 내부 구조 변경 시 API 계약에 영향을 최소화하기 위함입니다.
 */
@Getter
public class InsuranceProductResponse {

    private final Long id;

    // ── 기본 정보 ───────────────────────────────────────────────────────────────
    private final String productName;
    private final String providerType;      // TELECOM(통신사 제공) / CARD(카드사 제공)
    private final String providerName;      // 제공사명 예) SK텔레콤, 신한카드

    // ── 청구 정보 ───────────────────────────────────────────────────────────────
    private final Integer billingCycleMonths;   // 청구 주기(개월)
    private final Integer billingAmount;         // 청구 금액(원)
    private final Integer monthlyFeeEquivalent;  // 월 환산 보험료(원)

    // ── 보장 정보 ───────────────────────────────────────────────────────────────
    private final Integer coveragePerIncident;  // 1회 보장 한도(원)
    private final Integer annualLimit;           // 연간 보장 한도(원)
    private final Integer annualClaimLimit;      // 연간 최대 청구 횟수

    // ── 자기부담금 ──────────────────────────────────────────────────────────────
    private final String selfPayType;            // FIXED(정액) / RATE(정률)
    private final Integer selfPayAmount;         // 정액 자기부담금(원)
    private final BigDecimal selfPayRate;        // 정률 자기부담금 비율(0.00 ~ 100.00)
    private final Integer minSelfPayAmount;      // 정률 계산 시 최소 자기부담금(원)

    // ── 청구 채널 ───────────────────────────────────────────────────────────────
    private final String claimChannelType;       // WEBSITE / KAKAO
    private final String claimChannelValue;      // 채널 URL 또는 카카오 채널 ID

    // ── 비고 ────────────────────────────────────────────────────────────────────
    private final String summaryNote;

    private final LocalDateTime createdAt;

    /** InsuranceProduct 엔티티 → 응답 DTO 변환 */
    private InsuranceProductResponse(InsuranceProduct p) {
        this.id = p.getId();
        this.productName = p.getProductName();
        this.providerType = p.getProviderType();
        this.providerName = p.getProviderName();
        this.billingCycleMonths = p.getBillingCycleMonths();
        this.billingAmount = p.getBillingAmount();
        this.monthlyFeeEquivalent = p.getMonthlyFeeEquivalent();
        this.coveragePerIncident = p.getCoveragePerIncident();
        this.annualLimit = p.getAnnualLimit();
        this.annualClaimLimit = p.getAnnualClaimLimit();
        this.selfPayType = p.getSelfPayType();
        this.selfPayAmount = p.getSelfPayAmount();
        this.selfPayRate = p.getSelfPayRate();
        this.minSelfPayAmount = p.getMinSelfPayAmount();
        this.claimChannelType = p.getClaimChannelType();
        this.claimChannelValue = p.getClaimChannelValue();
        this.summaryNote = p.getSummaryNote();
        this.createdAt = p.getCreatedAt();
    }

    public static InsuranceProductResponse from(InsuranceProduct p) {
        return new InsuranceProductResponse(p);
    }
}
