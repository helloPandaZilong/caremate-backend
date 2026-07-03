package com.caremate.batch.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "monthly_settlements",
        uniqueConstraints = @UniqueConstraint(columnNames = {"repair_shop_id", "settlement_month"})
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MonthlySettlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK: repair_shops.id
    @Column(name = "repair_shop_id", nullable = false)
    private Long repairShopId;

    // 연월 (예: 2026-06)
    @Column(name = "settlement_month", nullable = false, length = 7)
    private String settlementMonth;

    // 월 누적 결제(매출) 총액 — 집계성이므로 BIGINT
    @Column(name = "total_payment_amount", nullable = false)
    private long totalPaymentAmount;

    // 월 결제 완료 건수
    @Column(name = "order_count", nullable = false)
    private int orderCount;

    // 월 고객 예상 환급 총합 (참고용) — 집계성이므로 BIGINT
    @Column(name = "total_expected_refund_amount", nullable = false)
    private long totalExpectedRefundAmount;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_status", nullable = false, length = 20,
            columnDefinition = "VARCHAR(20) NOT NULL DEFAULT 'PENDING'")
    private BillingStatus billingStatus = BillingStatus.PENDING;

    @Column(name = "notified_at")
    private LocalDateTime notifiedAt;

    // 관리자가 직접 지정한 납부 기한 (null이면 서비스에서 익월 5일로 계산)
    @Column(name = "due_date", length = 10)
    private String dueDate;

    // 납부 마감 하루 전 알림 발송 시각
    @Column(name = "due_reminded_at")
    private LocalDateTime dueRemindedAt;

    public enum BillingStatus { PENDING, NOTIFIED, PAID, OVERDUE }

    public void markNotified(String dueDate) {
        this.billingStatus = BillingStatus.NOTIFIED;
        this.notifiedAt = LocalDateTime.now();
        this.dueDate = dueDate;
    }

    public void updateDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public void markDueReminded() {
        this.dueRemindedAt = LocalDateTime.now();
    }

    @Builder
    public MonthlySettlement(Long repairShopId, String settlementMonth,
                             long totalPaymentAmount, int orderCount,
                             long totalExpectedRefundAmount, LocalDateTime createdAt,
                             BillingStatus billingStatus, LocalDateTime notifiedAt) {
        this.repairShopId = repairShopId;
        this.settlementMonth = settlementMonth;
        this.totalPaymentAmount = totalPaymentAmount;
        this.orderCount = orderCount;
        this.totalExpectedRefundAmount = totalExpectedRefundAmount;
        this.createdAt = createdAt;
        this.billingStatus = billingStatus != null ? billingStatus : BillingStatus.PENDING;
        this.notifiedAt = notifiedAt;
    }
}
