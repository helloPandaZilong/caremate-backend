package com.caremate.settlement.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * repair_orders.insurance_snapshot (JSON) 의 배열 원소 1개.
 *
 * 접수 시점에 고객이 선택한 가입 보험 + 그 시점의 약관 조건을 "동결"한 스냅샷.
 * 정산 엔진은 현재 ACTIVE 보험 전체가 아니라 이 스냅샷을 입력으로 사용.
 */
@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class InsuranceSnapshotItem {

    /** member_insurance_policies.id — 누적 한도 가산 대상 식별용 */
    private Long policyId;

    /** TELECOM / CARD */
    private String providerType;

    /** 제공사명(KT, 하나카드 등) */
    private String providerName;

    /** 스냅샷에 저장된 우선순위(엔진이 재정렬할 수 있음) */
    private Integer claimOrder;

    /** 사고 1건당 보상 한도 */
    private Integer coveragePerIncident;

    /** 연간 누적 보상 한도 */
    private Integer annualLimit;

    /** 연간 청구 가능 횟수 */
    private Integer annualClaimLimit;

    /** FIXED / RATE */
    private String selfPayType;

    /** 자부담 고정액(FIXED) */
    private Integer selfPayAmount;

    /** 자부담 비율(RATE). 퍼센트 정수형(예: 25.00). 산식에서 반드시 /100 한다. */
    private BigDecimal selfPayRate;

    /** 비율형 자부담 하한선 */
    private Integer minSelfPayAmount;

    /** WEBSITE / KAKAO */
    private String claimChannelType;

    /** 제출 사이트 URL 또는 채널명 */
    private String claimChannelValue;

    public boolean isTelecom() {
        return "TELECOM".equalsIgnoreCase(providerType);
    }

    public boolean isCard() {
        return "CARD".equalsIgnoreCase(providerType);
    }

    public boolean isRate() {
        return "RATE".equalsIgnoreCase(selfPayType);
    }

    public boolean isFixed() {
        return "FIXED".equalsIgnoreCase(selfPayType);
    }
}