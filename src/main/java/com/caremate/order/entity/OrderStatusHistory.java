package com.caremate.order.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 상태 변경 이력 - INSERT ONLY (11.10 무결성 규칙).
 */
@Entity
@Table(name = "order_status_histories")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repair_order_id", nullable = false)
    private Long repairOrderId;

    @Column(name = "previous_status", nullable = false, length = 30)
    private String previousStatus;

    @Column(name = "changed_status", nullable = false, length = 30)
    private String changedStatus;

    /** NULL = 시스템 */
    @Column(name = "changed_by")
    private Long changedBy;

    @Column(columnDefinition = "TEXT")
    private String note;

    @Column(name = "changed_at", nullable = false)
    private LocalDateTime changedAt;

    @Builder
    private OrderStatusHistory(Long repairOrderId, String previousStatus, String changedStatus,
                               Long changedBy, String note) {
        this.repairOrderId = repairOrderId;
        this.previousStatus = previousStatus;
        this.changedStatus = changedStatus;
        this.changedBy = changedBy;
        this.note = note;
        this.changedAt = LocalDateTime.now();
    }
}
