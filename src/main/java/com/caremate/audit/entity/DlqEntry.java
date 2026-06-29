package com.caremate.audit.entity;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.time.LocalDateTime;

/**
 * 청구 패키지 생성 실패 DLQ 항목. MongoDB caremate_audit.claim_dispatch_dlq.
 * repairOrderId 당 1건만 유지: 재시도 실패 시 retryCount 증가, 성공 시 RESOLVED.
 */
@Document(collection = "claim_dispatch_dlq")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DlqEntry {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("dlq_id")
    private String dlqId;

    @Indexed(unique = true)
    @Field("repair_order_id")
    private Long repairOrderId;

    @Field("order_no")
    private String orderNo;

    @Field("requester_id")
    private Long requesterId;

    @Field("insurer_info")
    private String insurerInfo;

    @Field("error_code")
    private String errorCode;

    @Field("error_message")
    private String errorMessage;

    @Field("payload_summary")
    private String payloadSummary;

    @Field("retry_count")
    private int retryCount = 0;

    private DlqStatus status;

    @Field("first_failed_at")
    private LocalDateTime firstFailedAt;

    @Field("last_failed_at")
    private LocalDateTime lastFailedAt;

    @Field("resolved_at")
    private LocalDateTime resolvedAt;

    private DlqEntry(String dlqId, Long repairOrderId, String orderNo, Long requesterId,
                     String insurerInfo, String errorCode, String errorMessage, String payloadSummary) {
        this.dlqId = dlqId;
        this.repairOrderId = repairOrderId;
        this.orderNo = orderNo;
        this.requesterId = requesterId;
        this.insurerInfo = insurerInfo;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
        this.payloadSummary = payloadSummary;
        this.retryCount = 0;
        this.status = DlqStatus.PENDING;
        this.firstFailedAt = LocalDateTime.now();
        this.lastFailedAt = LocalDateTime.now();
    }

    public static DlqEntry create(String dlqId, Long repairOrderId, String orderNo, Long requesterId,
                                   String insurerInfo, String errorCode, String errorMessage,
                                   String payloadSummary) {
        return new DlqEntry(dlqId, repairOrderId, orderNo, requesterId,
                insurerInfo, errorCode, errorMessage, payloadSummary);
    }

    public void markRetrying() {
        this.status = DlqStatus.RETRYING;
    }

    /** 재시도 실패: retryCount 증가, 3회 이상이면 DEAD */
    public void markRetryFailed(String newErrorCode, String newErrorMessage) {
        this.retryCount++;
        this.errorCode = newErrorCode;
        this.errorMessage = newErrorMessage;
        this.lastFailedAt = LocalDateTime.now();
        this.status = (this.retryCount >= 3) ? DlqStatus.DEAD : DlqStatus.PENDING;
    }

    public void markResolved() {
        this.status = DlqStatus.RESOLVED;
        this.resolvedAt = LocalDateTime.now();
    }
}
