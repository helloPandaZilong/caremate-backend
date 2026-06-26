package com.caremate.claim.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 기능 C(청구하기(제출 패키지(zip) 다운로드)) — 청구 패키지 생성 로그.
 *
 * 패키지(PDF zip)는 S3에 저장하지 않고 다운로드 때마다 즉석 생성.
 *
 * 따라서 이 테이블은 파일/URL을 보관하지 않고, "이 주문이 청구(패키지 생성)됐다"는
 * 사실과 최초 생성일시만 기록.
 *
 * 용도 = 멱등 가드.
 * 다운로드는 무한 가능하지만,
 * 상태 전이(CLAIM_COMPLETED)·연간 누적 가산 같은 1회성 작업은
 * 이 로그가 이미 있으면 다시 일어나지 않게 막음.
 */
@Entity
@Table(name = "claim_packages_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ClaimPackageLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** FK(repair_orders.id) — 주문당 1건 (멱등 키) */
    @Column(name = "repair_order_id", nullable = false, unique = true)
    private Long repairOrderId;

    /** 최초 청구(패키지 생성)된 시각 */
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    private ClaimPackageLog(Long repairOrderId) {
        this.repairOrderId = repairOrderId;
        this.createdAt = LocalDateTime.now();
    }

    public static ClaimPackageLog create(Long repairOrderId) {
        return new ClaimPackageLog(repairOrderId);
    }
}