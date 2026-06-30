package com.caremate.audit.entity;

import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

/**
 * 결제 데이터 무결성 감사 로그. MongoDB caremate_audit.payment_integrity_logs.
 * 결제 불변 필드의 SHA-256 해시를 저장하고 관리자 수동 검증 시 재계산·비교.
 */
@Document(collection = "payment_integrity_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PaymentIntegrityLog {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("payment_id")
    private Long paymentId;

    @Field("repair_order_id")
    private Long repairOrderId;

    @Field("member_id")
    private Long memberId;

    @Field("total_paid_amount")
    private int totalPaidAmount;

    @Field("payment_method")
    private String paymentMethod;

    @Field("pg_receipt_url")
    private String pgReceiptUrl;

    @Field("paid_at")
    private LocalDateTime paidAt;

    /** 스캔 시점에 계산된 SHA-256 해시 (기준값) */
    @Indexed
    @Field("expected_hash")
    private String expectedHash;

    /** 가장 최근 검증 시 계산된 해시 (null = 미검증) */
    @Field("verified_hash")
    private String verifiedHash;

    private IntegrityStatus status;

    @Field("scanned_at")
    private LocalDateTime scannedAt;

    @Field("verified_at")
    private LocalDateTime verifiedAt;

    @Builder
    public PaymentIntegrityLog(Long paymentId, Long repairOrderId, Long memberId,
                                int totalPaidAmount, String paymentMethod, String pgReceiptUrl,
                                LocalDateTime paidAt, String expectedHash) {
        this.paymentId = paymentId;
        this.repairOrderId = repairOrderId;
        this.memberId = memberId;
        this.totalPaidAmount = totalPaidAmount;
        this.paymentMethod = paymentMethod;
        this.pgReceiptUrl = pgReceiptUrl;
        this.paidAt = paidAt;
        this.expectedHash = expectedHash;
        this.status = IntegrityStatus.PENDING;
        this.scannedAt = LocalDateTime.now();
    }

    /** 검증 결과 반영 */
    public void applyVerification(String verifiedHash) {
        this.verifiedHash = verifiedHash;
        this.verifiedAt = LocalDateTime.now();
        this.status = this.expectedHash.equals(verifiedHash)
                ? IntegrityStatus.VERIFIED
                : IntegrityStatus.TAMPERED;
    }

    /** 재스캔 시 기준 해시 갱신 (PENDING 상태로 초기화) */
    public void rescan(String newHash) {
        this.expectedHash = newHash;
        this.verifiedHash = null;
        this.verifiedAt = null;
        this.status = IntegrityStatus.PENDING;
        this.scannedAt = LocalDateTime.now();
    }
}
