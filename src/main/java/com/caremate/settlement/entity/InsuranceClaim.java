package com.caremate.settlement.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 임시 엔티티 — 5번 담당자의 실제 엔티티 공유 시 교체
 */
@Entity
@Table(name = "insurance_claims")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class InsuranceClaim {

    public enum ClaimStatus {
        CALCULATED, PACKAGE_READY, SETTLED, VOID
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", nullable = false)
    private Long paymentId;

    @Column(name = "member_insurance_policy_id", nullable = false)
    private Long memberInsurancePolicyId;

    @Column(name = "claim_order", nullable = false)
    private int claimOrder;

    @Column(name = "base_amount", nullable = false)
    private int baseAmount;

    @Column(name = "expected_amount", nullable = false)
    private int expectedAmount;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ClaimStatus status;

    @Column(name = "claim_month", nullable = false, length = 7)
    private String claimMonth;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Builder
    public InsuranceClaim(Long paymentId, Long memberInsurancePolicyId, int claimOrder,
                          int baseAmount, int expectedAmount, ClaimStatus status,
                          String claimMonth, LocalDateTime createdAt) {
        this.paymentId = paymentId;
        this.memberInsurancePolicyId = memberInsurancePolicyId;
        this.claimOrder = claimOrder;
        this.baseAmount = baseAmount;
        this.expectedAmount = expectedAmount;
        this.status = status != null ? status : ClaimStatus.CALCULATED;
        this.claimMonth = claimMonth;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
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

    public void void_() {
        this.status = ClaimStatus.VOID;
    }
}
