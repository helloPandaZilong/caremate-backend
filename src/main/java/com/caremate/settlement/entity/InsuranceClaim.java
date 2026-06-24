package com.caremate.settlement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 기능 1 — 결제 후 정산 엔진 트리거 + insurance_claims 산출 + expected_refund 반환.
 *
 * insurance_claims — 보험사별 분할 청구 건.
 *
 * payments 1건에 대해 보험 수만큼(통신사+카드사, 최대 2건) 생성.
 * 실수령액·심사결과는 추적하지 않으므로 actual_amount 컬럼은 없음.
 * status 는 CALCULATED → PACKAGE_READY → SETTLED 로만 전이됨.
 *
 */
@Entity
@Table(name = "insurance_claims")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InsuranceClaim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * FK(payments.id) — 부모 결제
     */
    @Column(name = "payment_id", nullable = false)
    private Long paymentId;

    /**
     * FK(member_insurance_policies.id) — 보험 계약(누적 가산 대상)
     */
    @Column(name = "member_insurance_policy_id", nullable = false)
    private Long memberInsurancePolicyId;

    /**
     * 1=통신사, 2=카드사 (우선순위대로 채번)
     */
    @Column(name = "claim_order", nullable = false)
    private int claimOrder;

    /**
     * 산식 입력 기준 금액
     */
    @Column(name = "base_amount", nullable = false)
    private int baseAmount;

    /**
     * 예상 환급액(안내 확정값)
     */
    @Column(name = "expected_amount", nullable = false)
    private int expectedAmount;

    /**
     * CALCULATED / PACKAGE_READY / SETTLED
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ClaimStatus status;

    /**
     * 정산 연월 (예: 2026-06)
     */
    @Column(name = "claim_month", nullable = false, length = 7)
    private String claimMonth;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Builder
    private InsuranceClaim(Long paymentId, Long memberInsurancePolicyId, int claimOrder,
                           int baseAmount, int expectedAmount, String claimMonth) {
        this.paymentId = paymentId;
        this.memberInsurancePolicyId = memberInsurancePolicyId;
        this.claimOrder = claimOrder;
        this.baseAmount = baseAmount;
        this.expectedAmount = expectedAmount;
        this.claimMonth = claimMonth;
        this.status = ClaimStatus.CALCULATED;  // 생성 시 항상 CALCULATED
        this.createdAt = LocalDateTime.now();   // 서버 타임스탬프만 사용(기획서 11.9)
    }

    /** 패키지 생성 완료 시: CALCULATED → PACKAGE_READY */
    public void markPackageReady() {
        if (this.status != ClaimStatus.CALCULATED) {
            throw new IllegalStateException(
                    "PACKAGE_READY 는 CALCULATED 상태에서만 가능합니다. 현재=" + this.status);
        }
        this.status = ClaimStatus.PACKAGE_READY;
    }

    /** 월말 배치 시: PACKAGE_READY → SETTLED */
    public void markSettled() {
        if (this.status != ClaimStatus.PACKAGE_READY) {
            throw new IllegalStateException(
                    "SETTLED 는 PACKAGE_READY 상태에서만 가능합니다. 현재=" + this.status);
        }
        this.status = ClaimStatus.SETTLED;
    }

    public enum ClaimStatus {
        CALCULATED, PACKAGE_READY, SETTLED
    }
}