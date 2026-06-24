package com.caremate.settlement.service;

/**
 * 기능 1 — 결제 후 정산 엔진 트리거 + insurance_claims 산출 + expected_refund 반환.
 *
 * member_insurance_policies 의 연간 누적값(annual_claim_count / annual_claimed_amount)
 * 조회·가산 포트.
 *
 * member_insurance_policies 는 insurance 도메인 소유.
 * 정산·청구 도메인이 이 컬럼에 쓰기를 해야 하므로(CLAIM_COMPLETED 시 가산) 포트로 분리.
 * 이 컬럼은 insurance(소유)/정산·청구(가산)/batch(매년 초기화)가 함께 만지는 지점이라
 * 충돌 위험이 가장 큼.
 * 컬럼 변경은 반드시 insurance 팀과 협의할 것.
 */
public interface PolicyAccumulatorPort {

    // 현재 연간 누적 상태 조회 (읽기 전용)
    Accumulator getAccumulator(Long policyId);

    /**
     * 연간 누적값 가산. CLAIM_COMPLETED 트랜잭션에서 호출.
     * annual_claim_count += 1, annual_claimed_amount += expectedAmount
     */
    void addAccumulation(Long policyId, int expectedAmount);

    record Accumulator(int claimCount, int claimedAmount) {}
}