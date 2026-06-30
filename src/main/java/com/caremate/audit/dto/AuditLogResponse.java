package com.caremate.audit.dto;

import com.caremate.audit.entity.AuditLog;
import com.caremate.audit.entity.AuditStatus;

import java.time.LocalDateTime;

public record AuditLogResponse(
        String id,
        String eventId,
        Long repairOrderId,
        String orderNo,
        Long requesterId,
        String insurerInfo,
        String eventType,
        AuditStatus status,
        String errorCode,
        String dlqId,
        int retryAttempt,
        String payloadSummary,
        LocalDateTime createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getEventId(),
                log.getRepairOrderId(),
                log.getOrderNo(),
                log.getRequesterId(),
                log.getInsurerInfo(),
                log.getEventType(),
                log.getStatus(),
                log.getErrorCode(),
                log.getDlqId(),
                log.getRetryAttempt(),
                log.getPayloadSummary(),
                log.getCreatedAt()
        );
    }
}
