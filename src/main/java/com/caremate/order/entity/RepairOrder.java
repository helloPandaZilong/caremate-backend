package com.caremate.order.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

@Entity
@Table(name = "repair_orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RepairOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "repair_shop_id", nullable = false)
    private Long repairShopId;

    @Column(name = "order_no", nullable = false, length = 50, unique = true)
    private String orderNo;

    @Column(name = "damage_description", nullable = false, columnDefinition = "TEXT")
    private String damageDescription;

    @Column(name = "reserved_visit_at", nullable = false)
    private LocalDateTime reservedVisitAt;

    /** 접수 시점 보험 약관 동결 JSON */
    @Column(name = "insurance_snapshot", nullable = false, columnDefinition = "JSON")
    @JdbcTypeCode(SqlTypes.JSON)
    private String insuranceSnapshot;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "rejected_reason", columnDefinition = "TEXT")
    private String rejectedReason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Builder
    private RepairOrder(Long memberId, Long repairShopId, String orderNo,
                        String damageDescription, LocalDateTime reservedVisitAt,
                        String insuranceSnapshot) {
        this.memberId = memberId;
        this.repairShopId = repairShopId;
        this.orderNo = orderNo;
        this.damageDescription = damageDescription;
        this.reservedVisitAt = reservedVisitAt;
        this.insuranceSnapshot = insuranceSnapshot;
        this.status = OrderStatus.RECEIVED;
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /**
     * 상태 전이 - 호출자가 전이 규칙을 검증한 뒤 호출.
     * 본 클래스는 INSERT-then-status-only-update 원칙(11.10)에 따라
     * 컬럼 단위 수정은 상태와 rejected_reason, updated_at으로 제한.
     */
    public void changeStatus(String newStatus) {
        this.status = newStatus;
        this.updatedAt = LocalDateTime.now();
    }

    public void reject(String newStatus, String reason) {
        this.status = newStatus;
        this.rejectedReason = reason;
        this.updatedAt = LocalDateTime.now();
    }
}
