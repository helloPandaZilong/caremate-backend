package com.caremate.insurance.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * [가정/참고용] insurance 도메인(2번) 소유 엔티티.
 *
 * 이 파일은 2번이 만들 것이다. 여기서는 PolicyAccumulatorAdapter 가 컴파일되도록
 * "이런 모양일 것"을 가정해 둔 최소 형태다. 2번 실제 엔티티를 받으면 이 파일은 삭제하고
 * 2번 것으로 교체한다. (연간 누적 컬럼과 가산 메서드의 존재만 약속하면 됨)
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

    /** FK: insurance_products.id — 제출 채널 조회(SubmissionLinkResolver)에 사용 */
    @Column(name = "insurance_product_id", nullable = false)
    private Long insuranceProductId;

    /** 올해 청구 횟수 (정산·청구가 가산, batch가 매년 초기화) */
    @Column(name = "annual_claim_count", nullable = false)
    private int annualClaimCount = 0;

    /** 올해 받은 금액 누적 */
    @Column(name = "annual_claimed_amount", nullable = false)
    private int annualClaimedAmount = 0;

    /** 기능 C(청구하기(제출 패키지(zip) 다운로드)) ClaimPackageService 호출 시 가산: 횟수 +1, 금액 += expected */
    public void addAnnualClaim(int expectedAmount) {
        this.annualClaimCount += 1;
        this.annualClaimedAmount += expectedAmount;
    }
}