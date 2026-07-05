package com.caremate.insurance.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 협업 인터페이스 합의 (9.3): 접수 시점 보험 약관 동결 JSON 1요소.
 * 5번 SettlementEngine은 이 스키마를 입력으로 사용.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class InsuranceSnapshotItem {
    private Long policyId;
    private String providerType;          // TELECOM / CARD
    private Integer claimOrder;           // 1=통신사, 2=카드사
    private String providerName;          // 제공사명(KT, 하나카드 등) — 예상 보험금 알림 표시용
    private Integer coveragePerIncident;
    private Integer annualLimit;
    private Integer annualClaimLimit;
    private String selfPayType;           // RATE / FIXED
    private BigDecimal selfPayRate;
    private Integer selfPayAmount;
    private Integer minSelfPayAmount;
    private String claimChannelType;      // WEBSITE / KAKAO
    private String claimChannelValue;
}
