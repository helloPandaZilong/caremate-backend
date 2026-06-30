package com.caremate.payment.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // FK: repair_orders.id (1:1)
    @Column(name = "repair_order_id", nullable = false, unique = true)
    private Long repairOrderId;

    // FK: members.id
    @Column(name = "member_id", nullable = false)
    private Long memberId;

    @Column(name = "total_paid_amount", nullable = false)
    private int totalPaidAmount;

    @Column(name = "expected_refund_amount", nullable = false)
    private int expectedRefundAmount = 0;

    @Column(name = "payment_method", nullable = false, length = 20)
    private String paymentMethod = "PG";

    @Column(name = "pg_receipt_url", nullable = false, length = 255)
    private String pgReceiptUrl;

    // 토스페이먼츠 결제 키값 (결제 취소/조회 시 필수). 기획서 DDL에는 없던 컬럼이나
    // PG 연동(취소 API 등)을 위해 실무적으로 반드시 보관해야 하는 값이라 추가했다.
    @Column(name = "payment_key", length = 200)
    private String paymentKey;

    @Column(name = "paid_at", nullable = false)
    private LocalDateTime paidAt;

    @Builder
    public Payment(Long repairOrderId, Long memberId, int totalPaidAmount,
                   int expectedRefundAmount, String paymentMethod,
                   String pgReceiptUrl, String paymentKey, LocalDateTime paidAt) {
        this.repairOrderId = repairOrderId;
        this.memberId = memberId;
        this.totalPaidAmount = totalPaidAmount;
        this.expectedRefundAmount = expectedRefundAmount;
        this.paymentMethod = (paymentMethod != null) ? paymentMethod : "PG";
        this.pgReceiptUrl = pgReceiptUrl;
        this.paymentKey = paymentKey;
        this.paidAt = paidAt;
    }

    // 정산 엔진 산출 후 예상 환급액 갱신
    public void updateExpectedRefundAmount(int expectedRefundAmount) {
        this.expectedRefundAmount = expectedRefundAmount;
    }

    // 환불 시 예상 환급액 초기화
    public void resetExpectedRefundAmount() {
        this.expectedRefundAmount = 0;
    }
}
