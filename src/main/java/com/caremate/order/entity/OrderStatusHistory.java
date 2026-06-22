package com.caremate.order.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * order_status_histories 테이블 (ERD 4.8) - INSERT ONLY
 * 애플리케이션 레벨에서 UPDATE/DELETE를 절대 수행하지 않는다.
 * changedBy = null 이면 시스템(스케줄러) 처리.
 */
@Entity
@Table(name = "order_status_histories")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderStatusHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "repair_order_id", nullable = false)
    private Long repairOrderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "previous_status", nullable = false, length = 30)
    private OrderStatus previousStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "changed_status", nullable = false, length = 30)
    private OrderStatus changedStatus;

    /** 시스템(스케줄러) 처리 시 null */
    @Column(name = "changed_by")
    private Long changedBy;

    @JdbcTypeCode(SqlTypes.LONGVARCHAR)
    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    @PrePersist
    void onCreate() {
        this.changedAt = LocalDateTime.now();
    }
}
