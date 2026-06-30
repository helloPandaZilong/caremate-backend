package com.caremate.order.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * repair_orders 테이블 (ERD 4.6) - 13장 order 도메인 패키지
 *
 * 주의: 이 테이블의 INSERT(접수 생성)는 2번(A/S 요청 고객 기능) 담당이다.
 * 4번은 상태 전이(accept/reject/start-repair/no-show)와 조회만 수행한다.
 * insurance_snapshot, damage_description 등은 생성 후 UPDATE 금지 컬럼이므로
 * 4번 Service에서는 절대 건드리지 않는다(상태/반려사유만 변경).
 */
@Entity
@Table(name = "repair_orders")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RepairOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "repair_shop_id", nullable = false)
    private Long repairShopId;

    @Column(name = "order_no", nullable = false, unique = true, length = 50)
    private String orderNo;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "damage_description", nullable = false, columnDefinition = "TEXT")
    private String damageDescription;

    @Column(name = "reserved_visit_at", nullable = false)
    private LocalDateTime reservedVisitAt;

    /** 접수 시점 보험 + 약관 동결 JSON (2번 담당, 4번은 읽기만) */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "insurance_snapshot", nullable = false, columnDefinition = "json")
    private String insuranceSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "rejected_reason", columnDefinition = "TEXT")
    private String rejectedReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void changeStatus(OrderStatus newStatus) {
        this.status = newStatus;
    }

    public void reject(OrderStatus newStatus, String reason) {
        this.status = newStatus;
        this.rejectedReason = reason;
    }
}
