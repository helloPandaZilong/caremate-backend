package com.caremate.settlement.service.port;

/**
 * 기능 A(결제 후 정산 엔진 - 올해 누적 조회)
 * 기능 C(청구하기(제출 패키지(zip) 다운로드))
 *
 * member_insurance_policies 의
 * 연간 누적값(annual_claim_count / annual_claimed_amount)
 * 조회,가산 포트.
 *
 */
public interface PolicyAccumulatorPort {

    // 현재 연간 누적 상태 조회 (읽기 전용)
    Accumulator getAccumulator(Long policyId);

    /**
     * 연간 누적값 가산. 기능 C(청구하기(제출 패키지(zip) 다운로드)) ClaimPackageService 호출 시 가산.
     * annual_claim_count += 1, annual_claimed_amount += expectedAmount
     */
    void addAccumulation(Long policyId, int expectedAmount);

    record Accumulator(int claimCount, int claimedAmount) {}
}