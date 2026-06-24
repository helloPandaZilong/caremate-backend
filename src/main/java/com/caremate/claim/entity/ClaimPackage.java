package com.caremate.claim.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 기능 B(결제 후 조회 - 보험 청구용 제출 패키지 조회/다운로드)
 *
 * claim_packages — 보험사 제출용 패키지 산출물
 *
 * 패키지 = 정형 리포트(repair_reports) + PG 영수증(payments.pg_receipt_url) 을 묶은 산출물.
 * 주문당 1개만 생성한다(repair_order_id UNIQUE → 멱등성/중복 생성 차단).
 * 보험사별 제출은 각 insurance_products.claim_channel_value 링크로 안내한다(여기 저장하지 않음).
 */
@Entity
@Table(
        name = "claim_packages",
        uniqueConstraints = @UniqueConstraint(name = "uk_claim_packages_order", columnNames = "repair_order_id")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClaimPackage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** FK(repair_orders.id), UNIQUE — 주문당 1개 */
    @Column(name = "repair_order_id", nullable = false, unique = true)
    private Long repairOrderId;

    /** 생성된 제출 패키지(PDF/zip) S3 경로 */
    @Column(name = "package_url", nullable = false, length = 500)
    private String packageUrl;

    @Column(name = "generated_at", nullable = false)
    private LocalDateTime generatedAt;

    @Builder
    private ClaimPackage(Long repairOrderId, String packageUrl) {
        this.repairOrderId = repairOrderId;
        this.packageUrl = packageUrl;
        this.generatedAt = LocalDateTime.now();
    }
}