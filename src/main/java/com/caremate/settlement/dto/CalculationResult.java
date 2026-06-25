package com.caremate.settlement.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * 기능 A(결제 후 정산 엔진) — SettlementCalculator 의 보험 1건 계산 결과.
 *
 * 정산 엔진이 보험 1건에 대해 산출한 결과.
 * 이 값들이 그대로 insurance_claims 1행으로 저장된다.
 *
 * 계산기 내부 산출물. 이 값들이 InsuranceClaim 1행으로 저장되고,
 * 엔진이 이를 모아 반환용 SettlementResult(engine 반환 DTO)로 변환.
 *
 */
@Getter
@Builder
public class CalculationResult {

    private final Long policyId;
    private final int claimOrder;       // 1=통신사 우선, 2=카드사 잔여
    private final String providerType;
    private final String providerName;
    private final int baseAmount;       // 산식 입력 기준 금액
    private final int selfPayAmount;    // 자기부담금
    private final int expectedAmount;   // 예상 환급액(안내 확정값)
    private final String claimChannelType;
    private final String claimChannelValue;
}