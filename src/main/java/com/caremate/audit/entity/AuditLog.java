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
 * 청구 패키지 생성 이벤트 감사 로그. MongoDB caremate_audit.claim_audit_logs.
 * 성공/실패 모든 시도를 기록하며, 재시도 이력도 포함.
 */
@Document(collection = "claim_audit_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuditLog {

    @Id
    private String id;

    @Indexed(unique = true)
    @Field("event_id")
    private String eventId;

    @Field("repair_order_id")
    private Long repairOrderId;

    @Field("order_no")
    private String orderNo;

    @Field("requester_id")
    private Long requesterId;

    @Field("insurer_info")
    private String insurerInfo;

    @Field("event_type")
    private String eventType;

    private AuditStatus status;

    @Field("error_code")
    private String errorCode;

    @Field("dlq_id")
    private String dlqId;

    @Field("retry_attempt")
    private int retryAttempt;

    @Field("payload_summary")
    private String payloadSummary;

    @Field("created_at")
    private LocalDateTime createdAt;

    @Builder
    private AuditLog(String eventId, Long repairOrderId, String orderNo, Long requesterId,
                     String insurerInfo, String eventType, AuditStatus status, String errorCode,
                     String dlqId, int retryAttempt, String payloadSummary) {
        this.eventId = eventId;
        this.repairOrderId = repairOrderId;
        this.orderNo = orderNo;
        this.requesterId = requesterId;
        this.insurerInfo = insurerInfo;
        this.eventType = eventType;
        this.status = status;
        this.errorCode = errorCode;
        this.dlqId = dlqId;
        this.retryAttempt = retryAttempt;
        this.payloadSummary = payloadSummary;
        this.createdAt = LocalDateTime.now();
    }
}
