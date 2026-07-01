package com.caremate.insurance.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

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

    @Column(name = "insurance_product_id", nullable = false)
    private Long insuranceProductId;

    /** TELECOM / CARD - 가입 시 product에서 복사(UNIQUE 강제용) */
    @Column(name = "provider_type", nullable = false, length = 20)
    private String providerType;

    @Column(name = "policy_number", nullable = false, length = 100)
    private String policyNumber;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "annual_claim_count", nullable = false)
    private Integer annualClaimCount;

    @Column(name = "annual_claimed_amount", nullable = false)
    private Integer annualClaimedAmount;

    /** ACTIVE / EXPIRED / DELETED */
    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static final String STATUS_ACTIVE = "ACTIVE";
    public static final String STATUS_EXPIRED = "EXPIRED";
    public static final String STATUS_DELETED = "DELETED";

    @Builder
    private MemberInsurancePolicy(Long memberId, Long insuranceProductId, String providerType,
                                  String policyNumber, LocalDate startDate, LocalDate endDate,
                                  Integer initialClaimCount, Integer initialClaimedAmount) {
        this.memberId = memberId;
        this.insuranceProductId = insuranceProductId;
        this.providerType = providerType;
        this.policyNumber = policyNumber;
        this.startDate = startDate;
        this.endDate = endDate;
        // 가입 전 이미 사용한 청구 이력이 있으면 초기값으로 반영 (없으면 0)
        this.annualClaimCount = initialClaimCount != null ? initialClaimCount : 0;
        this.annualClaimedAmount = initialClaimedAmount != null ? initialClaimedAmount : 0;
        this.status = STATUS_ACTIVE;
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    public void updateDetails(String policyNumber, LocalDate startDate, LocalDate endDate) {
        this.policyNumber = policyNumber;
        this.startDate = startDate;
        this.endDate = endDate;
        this.updatedAt = LocalDateTime.now();
    }

    public void markDeleted() {
        this.status = STATUS_DELETED;
        this.updatedAt = LocalDateTime.now();
    }

    public void addAnnualClaim(int expectedAmount) {
        this.annualClaimCount = this.annualClaimCount + 1;
        this.annualClaimedAmount = this.annualClaimedAmount + expectedAmount;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return STATUS_ACTIVE.equals(status);
    }
}