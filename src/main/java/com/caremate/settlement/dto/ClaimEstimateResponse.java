package com.caremate.settlement.dto;

import com.caremate.insurance.entity.InsuranceProduct;
import com.caremate.settlement.entity.InsuranceClaim;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;

/**
 * 기능 B — 예상 보험금 내역 화면용 응답 (보험 상품 정보 포함).
 *
 * 구성:
 *  - claim 에서: 청구 식별/금액/상태
 *  - insurance_products 에서: 상품명·제공사·보장한도·자기부담 조건·제출 채널
 *    (insurance_claims.memberInsurancePolicyId → policy.insuranceProductId → product)
 *
 * 제출 링크(claimChannelValue)는 여기 넣지 않는다.
 * 제출은 청구 후 버튼을 눌렀을 때 submission-link API 로 따로 조회한다.
 */
@Getter
@Builder
public class ClaimEstimateResponse {

    // ── 청구(claim) 정보 ──
    private final Long claimId;
    private final int claimOrder;        // 1=통신사, 2=카드사
    private final int baseAmount;        // 산식 기준 금액
    private final int expectedAmount;    // 예상 환급액 (화면 핵심 숫자)
    private final String status;         // CALCULATED / PACKAGE_READY / SETTLED
    private final String claimMonth;     // 예: 2026-06

    // ── 보험 상품(product) 정보 ──
    private final String productName;          // 예: KT 365 폰케어 2025(파손형)
    private final String providerType;         // TELECOM / CARD
    private final String providerName;         // 예: KT, 현대카드
    private final Integer coveragePerIncident; // 1회 보상 한도
    private final String selfPayType;          // FIXED / RATE
    private final Integer selfPayAmount;       // 자부담 정액(FIXED)
    private final BigDecimal selfPayRate;      // 자부담 비율(RATE), 예: 25.00
    private final Integer minSelfPayAmount;    // 최소 자부담(RATE)
    private final String claimChannelType;     // WEBSITE / KAKAO (버튼 라벨 분기용)

    /**
     * claim + product 를 합쳐 응답 생성.
     *
     * @param claim   insurance_claims 한 건
     * @param product 그 claim 의 보험 상품 (policy → product 로 조회한 것)
     */
    public static ClaimEstimateResponse of(InsuranceClaim claim, InsuranceProduct product) {
        return ClaimEstimateResponse.builder()
                .claimId(claim.getId())
                .claimOrder(claim.getClaimOrder())
                .baseAmount(claim.getBaseAmount())
                .expectedAmount(claim.getExpectedAmount())
                .status(claim.getStatus().name())
                .claimMonth(claim.getClaimMonth())
                .productName(product.getProductName())
                .providerType(product.getProviderType())
                .providerName(product.getProviderName())
                .coveragePerIncident(product.getCoveragePerIncident())
                .selfPayType(product.getSelfPayType())
                .selfPayAmount(product.getSelfPayAmount())
                .selfPayRate(product.getSelfPayRate())
                .minSelfPayAmount(product.getMinSelfPayAmount())
                .claimChannelType(product.getClaimChannelType())
                .build();
    }
}