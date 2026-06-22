package com.caremate.batch.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "batch_execution_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BatchExecutionLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 대상 연월 (예: 2026-06)
    @Column(name = "settlement_month", nullable = false, length = 7)
    private String settlementMonth;

    @Column(name = "executed_at", nullable = false)
    private LocalDateTime executedAt;

    @Column(name = "target_shop_count", nullable = false)
    private int targetShopCount;

    @Column(name = "success_count", nullable = false)
    private int successCount;

    @Column(name = "fail_count", nullable = false)
    private int failCount;

    // 집계 총액 — 집계성이므로 BIGINT
    @Column(name = "total_amount", nullable = false)
    private long totalAmount;

    // SUCCESS / PARTIAL_FAIL / FAILED
    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Builder
    public BatchExecutionLog(String settlementMonth, LocalDateTime executedAt,
                             int targetShopCount, int successCount, int failCount,
                             long totalAmount, String status) {
        this.settlementMonth = settlementMonth;
        this.executedAt = executedAt;
        this.targetShopCount = targetShopCount;
        this.successCount = successCount;
        this.failCount = failCount;
        this.totalAmount = totalAmount;
        this.status = status;
    }
}
