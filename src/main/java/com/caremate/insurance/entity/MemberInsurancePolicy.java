package com.caremate.insurance.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * [가정/참고용] insurance 도메인(2번) 소유 엔티티.
 * 2번 구현시 교체예정
 */
@Entity
@Table(name = "member_insurance_policies")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MemberInsurancePolicy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    /** 올해 청구 횟수 (정산·청구가 가산, batch가 매년 초기화) */
    @Column(name = "annual_claim_count", nullable = false)
    private int annualClaimCount = 0;

    /** 올해 받은 금액 누적 */
    @Column(name = "annual_claimed_amount", nullable = false)
    private int annualClaimedAmount = 0;

    /** CLAIM_COMPLETED 시 가산: 횟수 +1, 금액 += expected */
    public void addAnnualClaim(int expectedAmount) {
        this.annualClaimCount += 1;
        this.annualClaimedAmount += expectedAmount;
    }
}